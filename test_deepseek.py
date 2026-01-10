#!/usr/bin/env python3
"""
DeepSeek API 测试脚本
用于验证 DeepSeek API 密钥是否有效
"""

import os
import requests
import json

def test_deepseek_api():
    # 从环境变量获取API密钥
    api_key = os.getenv('DEEPSEEK_API_KEY')
    
    if not api_key:
        print("❌ DEEPSEEK_API_KEY 环境变量未设置")
        print("请先设置环境变量或确认GitHub Secrets已正确配置")
        return False
    
    # DeepSeek API 配置
    api_url = os.getenv("DEEPSEEK_API_URL", "https://api.deepseek.com/v1/chat/completions")
    fallback_url = os.getenv("DEEPSEEK_API_URL_FALLBACK", "https://api.deepseek.com/chat/completions")
    
    headers = {
        "Authorization": f"Bearer {api_key}",
        "Content-Type": "application/json"
    }

    payload = {
        "model": "deepseek-chat",
        "messages": [
            {
                "role": "user", 
                "content": "Hello, please test the API connection. Just reply 'API connection successful' if you receive this message."
            }
        ],
        "temperature": 0.3,
        "max_tokens": 100
    }

    try:
        print("🚀 正在测试 DeepSeek API 连接...")
        response = requests.post(api_url, headers=headers, json=payload, timeout=30)
        if not response.ok and fallback_url:
            print(f"⚠️ 主地址返回 {response.status_code}，尝试备用地址")
            response = requests.post(fallback_url, headers=headers, json=payload, timeout=30)
        
        if response.status_code == 200:
            result = response.json()
            content = result.get('choices', [{}])[0].get('message', {}).get('content', '')
            print("✅ API连接成功！")
            print(f"🤖 响应内容: {content}")
            return True
        else:
            print(f"❌ API请求失败，状态码: {response.status_code}")
            print(f"错误信息: {response.text[:1000]}")
            return False
            
    except requests.exceptions.Timeout:
        print("❌ 请求超时，请检查网络连接")
        return False
    except requests.exceptions.RequestException as e:
        print(f"❌ 请求错误: {e}")
        return False
    except Exception as e:
        print(f"❌ 未知错误: {e}")
        return False

def test_github_context():
    """测试GitHub环境变量"""
    pr_number = os.getenv('PR_NUMBER')
    repo_name = os.getenv('REPO_NAME')
    github_token = os.getenv('GITHUB_TOKEN')
    
    print()
    print("📋 GitHub 环境检查:")
    print(f"  PR_NUMBER: {'✅ 已设置' if pr_number else '❌ 未设置 (仅在PR工作流中可用)'}")
    print(f"  REPO_NAME: {'✅ 已设置' if repo_name else '❌ 未设置 (仅在PR工作流中可用)'}")
    print(f"  GITHUB_TOKEN: {'✅ 已设置' if github_token else '❌ 未设置 (仅在GitHub Actions中可用)'}")

if __name__ == "__main__":
    print("🔍 DeepSeek API 连接测试")
    print("=" * 50)
    
    success = test_deepseek_api()
    test_github_context()
    
    print()
    print("=" * 50)
    if success:
        print("🎉 DeepSeek API 测试成功！您的API密钥配置正确。")
        print("   当您创建PR时，AI代码审查将自动使用DeepSeek进行分析。")
    else:
        print("⚠️  DeepSeek API 测试失败！请检查您的API密钥。")
