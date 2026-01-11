# AI + DevOps 计划：阶段一（AI 代码审查）

本阶段目标：在 Campus Market 项目中引入 AI 代码审查，自动化发现风险并输出可操作的修复建议，形成可对外展示的“AI + DevOps”亮点。

---

## 目标与范围

- **目标**：自动审查 PR 代码变更，覆盖安全、性能、潜在 Bug 与规范性问题。
- **范围**：只分析 PR diff，不替代人工代码审查。
- **定位**：AI 辅助发现风险点，最终判断由我负责。

---

## 时间安排（1 天，6-8 小时）

- 09:00-10:00：注册 OpenAI/国内大模型 API，配置 GitHub Secrets
- 10:00-12:00：配置 `ai-code-review.yml` workflow + Python 脚本
- 14:00-15:00：本地测试脚本（mock PR diff）
- 15:00-16:00：创建测试 PR，验证端到端流程
- 16:00-17:00：优化 prompt，降低误报率

---

## 交付物

1. **GitHub Actions Workflow**
   - 路径：`.github/workflows/ai-code-review.yml`
2. **AI 审查脚本**
   - 路径：`scripts/ai-code-review.py`
3. **验证记录**
   - 测试 PR 与评论截图（本地保存即可）

---

## 实现方式（可面试描述）

1. PR 提交触发 `ai-code-review` workflow
2. `git diff` 仅提取代码文件变更（如 `.java/.ts/.vue`），并限制 diff 大小（默认 50KB）
3. 调用 LLM API（默认 `gpt-4o-mini`），提示词覆盖安全/性能/Bug/规范
4. 结果通过 GitHub API 以 PR 评论发布
5. 若 API 不可用或密钥缺失，流程自动跳过且不阻断 CI

---

## 验收标准

- ✅ PR 提交后能自动触发 AI 审查
- ✅ 审查评论格式清晰，包含问题描述 + 修复建议
- ✅ 至少识别出 1 类风险（例如空指针、SQL 注入或资源泄漏）

---

## 验证方法

1. 创建包含“空指针风险/SQL 注入风险”的测试 PR
2. 确认 PR 自动收到 AI 评论
3. 评估评论是否可操作（不是泛泛而谈）

---

## 关键决策点

- **模型选择**：OpenAI（效果好）vs 国内模型（稳定但质量略弱）
- **触发时机**：PR opened/synchronize（每次推送触发）
- **成本控制**：mini 模型 + diff 50KB 限制 + 低温度
- **安全控制**：跳过 fork PR，避免 secrets 泄漏

---

## 使用智谱（GLM）作为替代方案

1. 在智谱开放平台创建 API Key（保存为 `ZHIPU_API_KEY`）。
2. GitHub Secrets 配置：
   - `ZHIPU_API_KEY`：智谱 API Key
3. GitHub Variables（可选）：
   - `AI_PROVIDER`：`zhipu`
   - `ZHIPU_MODEL`：`glm-4-flash`（或其他模型）
4. Workflow 会自动使用智谱进行审查（无需改代码）。

---

## 使用 DeepSeek 作为替代方案

1. 在 DeepSeek 开放平台创建 API Key（保存为 `DEEPSEEK_API_KEY`）。
2. GitHub Secrets 配置：
   - `DEEPSEEK_API_KEY`：DeepSeek API Key
3. GitHub Variables（可选）：
   - `AI_PROVIDER`：`deepseek`
   - `DEEPSEEK_MODEL`：`deepseek-chat`（或其他模型）
4. Workflow 会自动使用 DeepSeek 进行审查（无需改代码）。

---

## 风险与局限

- 可能出现误报/漏报，需要人工复核
- 仅基于 diff，无法理解完整上下文
- API 失败或限流时需降级处理

---

## 面试问答模板

**Q：你怎么用 AI 做代码审查？**  
**A**：我在 GitHub Actions 集成 AI 审查。PR 触发后提取 diff（限制 50KB），用模型从安全/性能/Bug/规范四个维度分析，再把结果以 PR 评论发布。AI 只做辅助，我负责最终判断。

**Q：效果如何？**  
**A**：可以发现一些常见风险（空指针、SQL 注入、资源泄漏等），但仍有误报，所以我把它定位为“辅助工具”，而不是替代人工审查。

**Q：有什么局限？**  
**A**：只看 diff 缺少上下文，模型有误报；需要人工复核，且要控制成本与安全（如跳过 fork PR）。

---

## 阶段一完成后决策

- 满意 → 进入阶段二（性能回归检测）
- 不满意 → 调整 prompt 或加入规则化检测补强
