#!/usr/bin/env python3
"""
AI Code Review Script
使用大模型分析PR代码变更，自动发布审查意见
"""

import os
import sys
import json
import requests
try:
    from openai import OpenAI
except ImportError:
    OpenAI = None

# 配置
OPENAI_API_KEY = os.getenv('OPENAI_API_KEY')
GITHUB_TOKEN = os.getenv('GITHUB_TOKEN')
PR_NUMBER = os.getenv('PR_NUMBER')
REPO_NAME = os.getenv('REPO_NAME')
MODEL_NAME = os.getenv('AI_REVIEW_MODEL', 'gpt-4o-mini')
MAX_DIFF_CHARS = int(os.getenv('MAX_DIFF_CHARS', '50000'))
AI_PROVIDER = os.getenv('AI_PROVIDER', '').strip().lower()
ZHIPU_API_KEY = os.getenv('ZHIPU_API_KEY')
ZHIPU_MODEL = os.getenv('ZHIPU_MODEL', 'glm-4-flash')
ZHIPU_API_URL = os.getenv('ZHIPU_API_URL', 'https://open.bigmodel.cn/api/paas/v4/chat/completions')
DEEPSEEK_API_KEY = os.getenv('DEEPSEEK_API_KEY')
DEEPSEEK_MODEL = os.getenv('DEEPSEEK_MODEL', 'deepseek-chat')
DEEPSEEK_API_URL = os.getenv('DEEPSEEK_API_URL', 'https://api.deepseek.com/v1/chat/completions')
DEEPSEEK_API_URL_FALLBACK = os.getenv('DEEPSEEK_API_URL_FALLBACK', 'https://api.deepseek.com/chat/completions')

# 系统提示词
SYSTEM_PROMPT = """你是一位资深的Java/Spring Boot代码审查专家。请仅基于代码diff做审查，重点关注：

1. **安全漏洞**：SQL注入、XSS、未验证的用户输入、硬编码密钥
2. **性能问题**：N+1查询、死循环、不必要的同步、缓存未命中
3. **潜在Bug**：空指针风险、资源泄漏、并发问题、异常处理缺失
4. **代码规范**：命名不规范、过长函数、重复代码、缺少注释
5. **最佳实践**：违反SOLID原则、事务边界不当、缓存失效策略

请严格按以下Markdown格式输出（不要附加额外小节）：

## 审查摘要
- 变更范围：<简要描述>
- 风险结论：<有/无>

## 🔴 严重问题（Critical）
- 如果没有问题，写“无”

## 🟡 建议改进（Suggestion）
- 如果没有问题，写“无”

## ✅ 优秀实践（Good）
- 如果没有问题，写“无”

每个问题请包括：文件路径、行号（如果能推断）、问题描述、修复建议。
如果不确定，请标注“需人工确认”，避免误报。
"""

def read_diff():
    """读取PR diff"""
    try:
        with open('pr_diff.txt', 'r', encoding='utf-8') as f:
            content = f.read()
            if len(content) > MAX_DIFF_CHARS:
                print(f"⚠️ Diff exceeds {MAX_DIFF_CHARS} chars, truncating")
                content = content[:MAX_DIFF_CHARS]
            return content
    except Exception as e:
        print(f"Error reading diff: {e}")
        return ""

def call_openai_api(diff_content):
    """调用OpenAI API进行代码审查"""
    if OpenAI is None:
        return "⚠️ OpenAI SDK未安装，无法调用OpenAI审查"
    client = OpenAI(api_key=OPENAI_API_KEY)

    try:
        response = client.chat.completions.create(
            model=MODEL_NAME,  # 默认使用mini版本降低成本
            messages=[
                {"role": "system", "content": SYSTEM_PROMPT},
                {"role": "user", "content": f"请审查以下代码变更：\n\n```diff\n{diff_content}\n```"}
            ],
            temperature=0.3,  # 降低随机性，提高一致性
            max_tokens=2000
        )

        return response.choices[0].message.content
    except Exception as e:
        print(f"Error calling OpenAI API: {e}")
        return f"⚠️ AI审查失败: {str(e)}"

def call_zhipu_api(diff_content):
    """调用智谱 API 进行代码审查"""
    headers = {
        "Authorization": f"Bearer {ZHIPU_API_KEY}",
        "Content-Type": "application/json"
    }

    payload = {
        "model": ZHIPU_MODEL,
        "messages": [
            {"role": "system", "content": SYSTEM_PROMPT},
            {"role": "user", "content": f"请审查以下代码变更：\n\n```diff\n{diff_content}\n```"}
        ],
        "temperature": 0.3,
        "max_tokens": 2000
    }

    try:
        response = requests.post(ZHIPU_API_URL, headers=headers, json=payload, timeout=60)
        response.raise_for_status()
        data = response.json()
        content = data.get("choices", [{}])[0].get("message", {}).get("content")
        if not content:
            return f"⚠️ 智谱返回内容为空：{json.dumps(data)[:1000]}"
        return content
    except Exception as e:
        print(f"Error calling Zhipu API: {e}")
        return f"⚠️ 智谱审查失败: {str(e)}"

def call_deepseek_api(diff_content):
    """调用 DeepSeek API 进行代码审查"""
    headers = {
        "Authorization": f"Bearer {DEEPSEEK_API_KEY}",
        "Content-Type": "application/json"
    }

    payload = {
        "model": DEEPSEEK_MODEL,
        "messages": [
            {"role": "system", "content": SYSTEM_PROMPT},
            {"role": "user", "content": f"请审查以下代码变更：\n\n```diff\n{diff_content}\n```"}
        ],
        "temperature": 0.3,
        "max_tokens": 2000
    }

    def _post(url):
        return requests.post(url, headers=headers, json=payload, timeout=60)

    try:
        response = _post(DEEPSEEK_API_URL)
        if not response.ok and DEEPSEEK_API_URL_FALLBACK:
            print(f"⚠️ DeepSeek API returned {response.status_code}, retrying fallback URL")
            response = _post(DEEPSEEK_API_URL_FALLBACK)
        response.raise_for_status()
        data = response.json()
        content = data.get("choices", [{}])[0].get("message", {}).get("content")
        if not content:
            return f"⚠️ DeepSeek返回内容为空：{json.dumps(data)[:1000]}"
        return content
    except requests.HTTPError as e:
        detail = ""
        if e.response is not None:
            detail = e.response.text[:1000]
        print(f"Error calling DeepSeek API: {e} {detail}")
        return f"⚠️ DeepSeek审查失败: {e} {detail}"
    except Exception as e:
        print(f"Error calling DeepSeek API: {e}")
        return f"⚠️ DeepSeek审查失败: {str(e)}"

def resolve_provider():
    if AI_PROVIDER:
        return AI_PROVIDER
    if OPENAI_API_KEY:
        return "openai"
    if ZHIPU_API_KEY:
        return "zhipu"
    if DEEPSEEK_API_KEY:
        return "deepseek"
    return ""

def call_ai_review(diff_content, provider):
    if provider == "openai":
        return call_openai_api(diff_content)
    if provider == "zhipu":
        return call_zhipu_api(diff_content)
    if provider == "deepseek":
        return call_deepseek_api(diff_content)
    return f"⚠️ Unsupported AI_PROVIDER: {provider}"

def post_github_comment(review_content, provider):
    """将审查结果发布为PR评论"""
    url = f"https://api.github.com/repos/{REPO_NAME}/issues/{PR_NUMBER}/comments"

    headers = {
        "Authorization": f"token {GITHUB_TOKEN}",
        "Accept": "application/vnd.github.v3+json"
    }

    model_note = MODEL_NAME
    if provider == "zhipu":
        model_note = ZHIPU_MODEL
    if provider == "deepseek":
        model_note = DEEPSEEK_MODEL

    body = f"""## 🤖 AI Code Review

{review_content}

---
*Generated by AI Code Review Bot | Provider: {provider} | Model: {model_note}*
"""

    data = {"body": body}

    try:
        response = requests.post(url, headers=headers, json=data)
        response.raise_for_status()
        print("✅ Review comment posted successfully")
    except Exception as e:
        print(f"❌ Error posting comment: {e}")
        print("⚠️ Continue without failing the workflow")

def main():
    print("🚀 Starting AI Code Review...")

    provider = resolve_provider()
    if not provider:
        print("⚠️ No AI API key set, skipping AI review")
        return
    if provider == "openai" and not OPENAI_API_KEY:
        print("⚠️ OPENAI_API_KEY not set, skipping AI review")
        return
    if provider == "zhipu" and not ZHIPU_API_KEY:
        print("⚠️ ZHIPU_API_KEY not set, skipping AI review")
        return
    if provider == "deepseek" and not DEEPSEEK_API_KEY:
        print("⚠️ DEEPSEEK_API_KEY not set, skipping AI review")
        return
    if not GITHUB_TOKEN or not PR_NUMBER or not REPO_NAME:
        print("⚠️ Missing GitHub context, skipping AI review")
        return

    # 1. 读取diff
    print("📖 Reading PR diff...")
    diff_content = read_diff()

    if not diff_content.strip():
        print("⚠️ No code changes detected, skipping review")
        return

    print(f"📊 Diff size: {len(diff_content)} characters")

    # 2. 调用AI审查
    print(f"🧠 Analyzing code with AI provider: {provider}...")
    review_result = call_ai_review(diff_content, provider)

    # 3. 发布评论
    print("📝 Posting review to GitHub...")
    post_github_comment(review_result, provider)

    print("✅ AI Code Review completed!")

if __name__ == "__main__":
    main()
