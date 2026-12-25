# UM FloodWatch · Phase 2 共享数据审阅稿

2026-12-25 · 待 A/B 审阅。没有部署规则、建立数据库或运行模拟器。原提案保留 6 个顶层集合和 votes 子集合。下表是建议版本，尚未定稿。URL 改为对象路径，用户邮箱仍在 Authentication。所有 ID 使用文档路径，客户端不要重复写入同名 ID 字段。

## 字段字典

默认 String，? 表示必须出现但可为 null。时间用 Firebase Timestamp，由服务器时间生成。坐标用 GeoPoint。字段名区分大小写。

|路径|字段|
|---|---|
|users/{uid}|name, role, commuteMode, subscribedZoneIds: List<String>, createdAt: Timestamp|
|campus_zones/{zoneId}|name, zoneType, location: GeoPoint, pedestrianStatus, vehicleStatus, isFloodProne: boolean, latestReportId?, updatedAt: Timestamp, expiresAt: Timestamp?|
|flood_reports/{reportId}|userId, zoneId, incidentType, description, location: GeoPoint, photoPath, reportedSeverity, estimatedWaterLevelCm: Long?, aiSeverity?, aiSummary?, verificationStatus, status, createdAt: Timestamp, updatedAt: Timestamp|
|flood_reports/{reportId}/votes/{uid}|voteType, createdAt: Timestamp|
|alerts/{alertId}|zoneId, reportId?, title, message, severity, sourceType, alternativeZoneId?, isActive: boolean, createdAt: Timestamp, expiresAt: Timestamp|
|emergency_contacts/{contactId}|departmentName, phoneNumber, description|
|weather_data/{zoneId}|zoneId, rainfallMmLastHour: Double, riskLevel, recordedAt: Timestamp|

- role 为 STUDENT / STAFF / VISITOR，自报资料，绝不授权。commuteMode 为 WALKING / DRIVING / MOTORCYCLING。建议驾驶与摩托车共用 vehicleStatus，待确认。
- zoneType 暂定 GATE / FACULTY / COLLEGE / ROAD / WALKWAY。两种 status 均为 UNKNOWN / SAFE / CAUTION / UNSAFE。缺失或过期显示 UNKNOWN 和最后更新时间。历史热点只作为背景。没有新举报不能推断安全。
- incidentType 为 FLOOD / BLOCKED_ROAD / FALLEN_TREE。reportedSeverity、alerts.severity 和非空 aiSeverity 为 LOW / MEDIUM / HIGH。verificationStatus 为 PENDING / ANALYZED / REVIEW_REQUIRED / FAILED。无法判断时用 REVIEW_REQUIRED 和空 aiSeverity。status 为 ACTIVE / RESOLVED。AI 分析成功不表示事件正式核实。
- 水深仅为举报人估计，未知填 null，非水灾也填 null。不得要求用户涉水测量。sourceType 为 COMMUNITY_REPORT / WEATHER_RISK。riskLevel 为 UNKNOWN / LOW / MEDIUM / HIGH，必须确认天气数据的单位和时间窗再映射。weather_data 仅保留各区最新值，无历史序列。若需历史，改用独立 weatherId 按时间查询。
- alert.reportId 可空，天气预警无需虚构举报。alternativeZoneId 仅为建议，状态过期或缺失时不推荐。expiresAt 必须晚于 createdAt。联系人只录入核验过的校方信息。
- 订阅数组仅保存预设 zoneId。它本身不发送推送。B 负责后续将订阅映射到公开区域通知主题，或在私有文档管理设备令牌，禁止公开令牌。

## 接口和权限建议

A 预生成 reportId，上传到 reports/{uid}/{reportId}/photo.jpg，再提交同路径 photoPath。上传失败不发布带坏链接的报告。B 只处理已确认存在的对象，校验图片、移除敏感元数据，重复触发按 reportId 去重。尚未启用 Storage 时，仅使用模拟器示例，勿将样例数据写到正式数据库。

1. 未登录默认拒绝。访客若用匿名 Auth，只读已发布的区域、有效预警、紧急联系人。注册用户建议要求已验证邮箱才可举报和投票。匿名身份也有 UID，单独检查 request.auth != null 不够。
2. users 仅本人 get，禁止 list。字段白名单、类型、长度、枚举、订阅数量上限必须校验。createdAt 使用 request.time，不允许修改。不要将密码、令牌或授权角色写入资料。
3. 报告创建仅限本人，校验 userId、有效 zoneId、对象路径、类型、枚举、时间、文本长度。使用 keys().hasAll 和 hasOnly，拒绝额外字段。强制 ACTIVE、PENDING、AI 两字段 null。客户端不可更新或删除报告。仅本人可读自己的原始报告。公开 feed 采用后端生成的脱敏投影，建议另设 public_reports/{reportId}，只含 zoneId、incidentType、reportedSeverity、createdAt、status 和发布状态。不要复制精确坐标、身份、原图或未经处理的描述。客户端禁止写这个集合。若不增加集合，可用后端返回脱敏结果。
4. votes 按本人 UID 创建，禁止代投、直接写计数及覆盖原票，检查父报告存在、ACTIVE、已发布，voteType 为 CONFIRM / CLEARED。公开客户端不列出投票人。CLEARED 仅为反馈，不能直接解除事件。由团队制定复核与撤销规则。删除父文档时安排子集合清理。
5. 所有 Android 客户端禁止写 campus_zones、alerts、emergency_contacts、weather_data、公开投影和所有 AI 字段。后端 Admin SDK 另受 IAM 约束，必须自行校验。禁止将管理员凭据放入 APK。采用默认拒绝，排查所有重叠 allow 规则。
6. Storage 建议只允许已验证用户在自己路径创建单张 JPEG，暂定上限 5 MiB。禁止覆盖、列目录、跨用户读取及删除。文件名和 MIME 校验不能证明真实内容。后端验证后再处理，定期清理孤立文件。规则未测试前保持生产库拒绝访问。

## 查询、索引与验收

Firestore 使用 ID 关联，无自动外键、JOIN 或级联删除。客户端读权限必须与查询约束一致。单字段优先采用自动索引。以下是候选复合索引，按实际查询提示建立。

|用途|建议字段顺序|
|---|---|
|本人历史|flood_reports: userId ASC, createdAt DESC|
|公开事件|public_reports: status ASC, createdAt DESC|
|区域事件|public_reports: zoneId ASC, status ASC, createdAt DESC|
|区域通知|alerts: zoneId ASC, isActive ASC, expiresAt ASC|

预警查询约束 isActive 并处理过期。若规则强制时间条件，必须实测查询与服务端时间是否兼容。仅在选定候选集上按区域中心距离做本地排序并注明范围，不能宣称全库最近。小型校园地图直接读取 zones，限制重复监听。

Java 模型使用 public 无参构造、可读写属性、Long/Double 包装可空数字、Timestamp、GeoPoint、List<String>。isFloodProne 使用 @PropertyName("isFloodProne") 显式绑定 getter 和 setter，或使用同名 public 字段，验证双向序列化。用快照 getId() 读取 ID。

以下全部未测试。使用本地 Firebase Emulator Suite，访客、A 用户、B 用户均用普通客户端身份，可信环境仅准备样本。
- 允许本人创建合法 PENDING 报告；拒绝伪造 UID、额外字段、预填 AI 结果、直接 RESOLVED。
- 拒绝跨用户读写资料、未约束的报告列表、伪造 STAFF 后改区域、客户端生成预警。
- 允许读取脱敏发布记录；拒绝读取他人原图、重复或代投、对已结束事件投票。
- 拒绝 Storage 路径越权、覆盖、超限和错误 MIME；验证真实 JPEG 的创建与本人读取。
- 模拟 AI 失败、重复事件、旧任务较晚返回，检查不会覆盖更新的区域判断。断网重启验证已缓存记录和时间提示。
- 单独验证 100 位并发用户的页面加载时间。安全规则测试无法替代性能测试。
