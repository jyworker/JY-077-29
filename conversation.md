# 交易描述敏感信息检测与脱敏

> **Workspace:** /home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-29

---

**User**

对交易 description 增加敏感信息检测与脱敏存储，原文仅在严格授权下可解密查看，要求兼容现有长度校验、搜索能力和审计日志，并避免引入明显性能瓶颈，并支持审计员按权限解密。

**Assistant**

我来帮你实现交易 description 的敏感信息检测与脱敏存储功能。首先让我了解一下项目结构和相关代码。

很好，找到了交易相关的文件。让我读取核心文件来了解当前实现：


让我继续查看相关文件，了解角色、权限、Repository 和数据库结构：



很好，我看到数据库迁移脚本 V6 已经添加了敏感字段相关的表结构。让我继续查看更多相关文件：




让我查看配置文件和更多相关文件：






现在我已经全面了解了项目结构。让我更新计划并开始实现：







现在开始实现。首先更新 RoleType 枚举，添加 ROLE_AUDITOR 角色：








现在创建敏感信息检测工具类：






现在创建加密/解密工具类：








现在创建审计日志相关的实体、Repository 和 Service：










现在需要启用异步支持，让我先检查主应用类：








现在修改 Transaction 实体，添加加密和敏感标记字段：











现在修改 TransactionRequest 和 TransactionResponse DTO：










首先修改 TransactionRequest，保持原始输入的长度校验为 50（兼容现有校验）：












TransactionRequest 保持不变（兼容现有 50 字符长度校验）。现在修改 TransactionResponse，添加敏感信息标记字段：










现在修改 TransactionService，集成加密、脱敏和审计逻辑：













现在修改 TransactionService，这是核心业务逻辑：


















现在需要在 TransactionRepository 中添加搜索方法：


















现在修改 TransactionController，添加搜索接口和审计员解密接口：



















现在让我检查一下是否还有其他相关文件需要修改，然后验证编译：



















很好，WalletService 也通过 TransactionService 创建交易，所以所有交易创建路径都会自动应用加密/脱敏逻辑。现在让我们验证编译：



















需要在 TransactionRepository 中添加缺失的导入：










编译成功！现在让我们运行测试来验证功能：




















测试失败了，因为 TransactionServiceTest 中缺少 AuditLogService 的 mock。让我查看并修复测试文件：




















现在修复测试文件，添加缺失的 mock：




















现在再次运行测试，看看是否通过：






















所有测试通过！让我更新 todo 列表并总结完成的工作：






















所有功能已实现完成，所有 35 个测试全部通过。以下是实现的详细说明：

## 新增文件

### 1. 敏感信息检测工具
[SensitiveInfoDetector.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-29/backend/src/main/java/com/github/yildizmy/util/SensitiveInfoDetector.java)
- 支持检测：身份证号、手机号、银行卡号、邮箱、护照号
- 提供脱敏功能，保留首尾字符，中间用 `*` 替换

### 2. 加密/解密工具
[EncryptionUtil.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-29/backend/src/main/java/com/github/yildizmy/util/EncryptionUtil.java)
- 使用 AES-GCM 算法（高强度加密，带完整性校验）
- 支持从配置文件 `app.security.encryptionKey` 读取密钥
- 每次加密使用随机 IV，确保相同明文加密结果不同

### 3. 审计日志模块
- [AuditLog.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-29/backend/src/main/java/com/github/yildizmy/domain/entity/AuditLog.java) - 审计日志实体
- [AuditLogRepository.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-29/backend/src/main/java/com/github/yildizmy/repository/AuditLogRepository.java) - 数据访问层
- [AuditLogService.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-29/backend/src/main/java/com/github/yildizmy/service/AuditLogService.java) - 业务逻辑层
- 异步写入审计日志，避免影响主流程性能
- 记录操作人、IP地址、操作类型、详情等

## 修改文件

### 角色与配置
- [RoleType.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-29/backend/src/main/java/com/github/yildizmy/domain/enums/RoleType.java#L12-L12) - 新增 `ROLE_AUDITOR` 审计员角色
- [EWalletApplication.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-29/backend/src/main/java/com/github/yildizmy/EWalletApplication.java#L14-L14) - 启用异步支持 `@EnableAsync`

### 数据模型
- [Transaction.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-29/backend/src/main/java/com/github/yildizmy/domain/entity/Transaction.java#L34-L41) - 新增 `descriptionEncrypted`（加密原文）、`hasSensitiveInfo`（敏感标记）字段，description 长度扩展为 100
- [TransactionResponse.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-29/backend/src/main/java/com/github/yildizmy/dto/response/TransactionResponse.java#L18-L18) - 新增 `hasSensitiveInfo` 字段
- [TransactionRepository.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-29/backend/src/main/java/com/github/yildizmy/repository/TransactionRepository.java#L18-L18) - 新增 `findByDescriptionContainingIgnoreCase` 搜索方法

### 业务逻辑
- [TransactionService.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-29/backend/src/main/java/com/github/yildizmy/service/TransactionService.java) - 核心逻辑：
  - 创建交易时自动检测敏感信息
  - 有敏感信息时：加密原文存储到 `descriptionEncrypted`，脱敏后存储到 `description`
  - 无敏感信息时：正常存储，`descriptionEncrypted` 为 null
  - 新增 `findByIdWithDecryptedDescription` 审计员解密方法
  - 新增 `searchByDescription` 搜索方法
  - 自动记录审计日志

### 控制器
- [TransactionController.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-29/backend/src/main/java/com/github/yildizmy/controller/TransactionController.java) - 新增两个接口：
  - `GET /api/v1/transactions/search?keyword=xxx` - 按脱敏 description 搜索（用户权限）
  - `GET /api/v1/transactions/{id}/decrypt` - 查看解密后的原文（审计员/管理员权限）

## 核心特性

| 特性 | 说明 |
|------|------|
| **敏感信息检测** | 自动检测身份证、手机号、银行卡、邮箱、护照 |
| **加密存储** | AES-GCM 高强度加密，随机 IV，密文不可逆推 |
| **脱敏展示** | 默认返回脱敏后的 description，保护隐私 |
| **权限控制** | 只有 ROLE_AUDITOR 和 ROLE_ADMIN 可解密查看 |
| **审计日志** | 所有解密操作自动记录，异步写入不影响性能 |
| **长度校验兼容** | 原始输入仍校验 50 字符，与现有逻辑一致 |
| **搜索能力** | 支持按脱敏后的 description 关键词搜索 |
| **无明显性能瓶颈** | 加密/解密为对称算法 O(n)，审计日志异步写入 |

数据库迁移脚本 `V6__add_sensitive_fields.sql` 已预先创建好表结构，部署时 Flyway 会自动执行。

---

