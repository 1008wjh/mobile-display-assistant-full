# 腾讯云IM配置指南

## 一、腾讯云控制台配置

### 1.1 登录腾讯云IM控制台

1. 访问 [腾讯云IM控制台](https://console.cloud.tencent.com/im)
2. 选择目标应用（如果没有则创建新应用）
3. 记录 `SDKAppID`

### 1.2 获取密钥

1. 进入 **开发辅助** → **UserSig工具**
2. 生成测试密钥或使用服务端SDK生成
3. 记录 `SecretKey`

### 1.3 配置回调URL

1. 进入 **回调配置**
2. 点击 **添加回调配置**
3. 配置项：
   - **回调URL**: `http://747ea38c.r38.cpolar.top/v1/im/webhook`
   - **回调类型**: 
     - ☑️ C2C发送前回调 (C2C.CallbackBeforeSendMsg)
     - ☑️ C2C发送后回调 (C2C.CallbackAfterSendMsg)
   - **回调签名密钥**: `dev_token_12345`（开发环境）
   - **是否启用**: ✅ 启用

### 1.4 配置事件订阅

1. 进入 **事件订阅**
2. 配置事件：
   - 用户登录/登出
   - 消息发送（发送前、发送后）
   - 消息已读

---

## 二、本地开发配置（内网穿透）

### 2.1 使用cpolar

```bash
# 1. 安装cpolar
npm install -g cpolar

# 2. 认证
cpolar authtoken YOUR_AUTH_TOKEN

# 3. 启动隧道
cpolar http 8080

# 4. 获取公网URL
# 返回类似: http://747ea38c.r38.cpolar.top
```

### 2.2 回调URL测试

使用curl测试回调接口：

```bash
# 测试发送前回调
curl -X POST http://747ea38c.r38.cpolar.top/v1/im/webhook \
  -H "Content-Type: application/json" \
  -d '{
    "CallbackCommand": "C2C.CallbackBeforeSendMsg",
    "From_Account": "user_1",
    "To_Account": "merchant_1",
    "MsgBody": [
      {
        "MsgType": "TIMTextElem",
        "MsgContent": {
          "Text": "测试消息内容"
        }
      }
    ],
    "MsgTime": '$(date +%s)',
    "MsgKey": "msg_test_001"
  }'

# 测试发送后回调
curl -X POST http://747ea38c.r38.cpolar.top/v1/im/webhook \
  -H "Content-Type: application/json" \
  -d '{
    "CallbackCommand": "C2C.CallbackAfterSendMsg",
    "From_Account": "user_1",
    "To_Account": "merchant_1",
    "MsgBody": [
      {
        "MsgType": "TIMTextElem",
        "MsgContent": {
          "Text": "测试消息内容"
        }
      }
    ],
    "MsgTime": '$(date +%s)',
    "MsgKey": "msg_test_002"
  }'
```

---

## 三、云端部署配置

### 3.1 域名和SSL配置

1. 购买域名并完成备案
2. 申请SSL证书
3. 配置Nginx反向代理

### 3.2 Nginx配置示例

```nginx
server {
    listen 443 ssl http2;
    server_name your-domain.com;

    ssl_certificate /etc/nginx/ssl/cert.pem;
    ssl_certificate_key /etc/nginx/ssl/key.pem;
    ssl_protocols TLSv1.2 TLSv1.3;
    ssl_ciphers HIGH:!aNULL:!MD5;

    # IM回调代理
    location /v1/im/webhook {
        proxy_pass http://backend:8080/v1/im/webhook;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        
        # 超时设置
        proxy_connect_timeout 60s;
        proxy_read_timeout 60s;
        proxy_send_timeout 60s;
        
        # 回调需要POST支持
        proxy_method POST;
    }

    # 健康检查
    location /v1/im/health {
        proxy_pass http://backend:8080/v1/im/health;
        proxy_set_header Host $host;
    }
}

# HTTP重定向到HTTPS
server {
    listen 80;
    server_name your-domain.com;
    return 301 https://$server_name$request_uri;
}
```

### 3.3 Docker Compose配置

```yaml
version: '3.8'

services:
  backend:
    image: mobile-assistant-merchant:latest
    container_name: merchant-backend
    ports:
      - "8080:8080"
    environment:
      - SPRING_PROFILES_ACTIVE=prod
      - IM_APP_ID=${IM_APP_ID}
      - IM_SECRET_KEY=${IM_SECRET_KEY}
      - IM_CALLBACK_URL=https://your-domain.com/v1/im/webhook
      - IM_CALLBACK_TOKEN=${IM_CALLBACK_TOKEN}
      - DB_HOST=mysql
      - DB_PORT=3306
      - DB_NAME=mobile_assistant
      - DB_USERNAME=${DB_USERNAME}
      - DB_PASSWORD=${DB_PASSWORD}
    depends_on:
      - mysql
    restart: unless-stopped

  mysql:
    image: mysql:8.0
    container_name: mysql
    ports:
      - "3306:3306"
    environment:
      - MYSQL_ROOT_PASSWORD=${MYSQL_ROOT_PASSWORD}
      - MYSQL_DATABASE=mobile_assistant
    volumes:
      - mysql_data:/var/lib/mysql
      - ./init.sql:/docker-entrypoint-initdb.d/init.sql
    restart: unless-stopped

volumes:
  mysql_data:
```

---

## 四、配置清单

### 4.1 开发环境配置

| 配置项 | 值 |
|-------|-----|
| 回调URL | `http://747ea38c.r38.cpolar.top/v1/im/webhook` |
| SDKAppID | 从控制台获取 |
| SecretKey | 从控制台获取 |
| 回调Token | `dev_token_12345` |
| 数据库 | `localhost:3306/mobile_assistant` |

### 4.2 生产环境配置

| 配置项 | 值 |
|-------|-----|
| 回调URL | `https://your-domain.com/v1/im/webhook` |
| SDKAppID | 从控制台获取 |
| SecretKey | 从控制台获取 |
| 回调Token | 从环境变量读取 |
| 数据库 | `${DB_HOST}:${DB_PORT}/${DB_NAME}` |

---

## 五、常见问题

### 5.1 回调接收不到

1. 检查内网穿透是否正常运行
2. 确认回调URL在控制台已配置
3. 检查防火墙是否放行80/443端口
4. 查看服务端日志确认请求是否到达

### 5.2 签名验证失败

1. 确认回调Token配置正确
2. 检查签名算法是否匹配
3. 查看腾讯云日志中的签名信息

### 5.3 消息未保存

1. 检查数据库连接是否正常
2. 查看服务端日志中的错误信息
3. 确认IM模块的Entity和Mapper是否正确配置

### 5.4 敏感词未生效

1. 确认敏感词表有数据
2. 检查敏感词开关是否启用
3. 查看日志确认敏感词检测逻辑执行

---

## 六、测试脚本

### 6.1 单元测试

```bash
# 在项目根目录执行
cd merchant-module
mvn test -Dspring.profiles.active=dev
```

### 6.2 集成测试

```bash
# 启动本地服务后执行
curl -X POST http://localhost:8080/v1/im/health
```

预期输出：
```json
{
  "status": "UP",
  "service": "IM Webhook",
  "timestamp": 1700000000000
}
```

### 6.3 完整流程测试

1. 配置腾讯云控制台回调URL
2. 启动本地后端服务
3. 确保cpolar正常运行
4. 在小程序中发送消息
5. 检查数据库是否保存消息
6. 检查日志确认敏感词处理

---

## 七、日志查看

### 7.1 关键日志关键词

- `[事前回调]` - 发送前回调处理日志
- `[事后回调]` - 发送后回调处理日志
- `[敏感词服务]` - 敏感词相关日志
- `[IM Webhook]` - 统一入口日志

### 7.2 日志级别建议

- **开发环境**: DEBUG（详细日志）
- **生产环境**: INFO（关键信息）
