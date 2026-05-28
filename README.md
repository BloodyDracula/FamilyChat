# FamilyChat — P2P голос/видео (Android + VPS)

Минимальный стек: **WebRTC P2P**, сервер только для **сигналинга** и **TURN**.

```
FamilyChat/
├── server/          # Node.js WebSocket signaling
├── coturn/          # TURN на VPS
└── android/         # Jetpack Compose + WebRTC
```

---

## 1. VPS: сигналинг (Node.js)

### Установка

```bash
ssh user@YOUR_VPS_IP
sudo apt update && sudo apt install -y nodejs npm
cd /opt/familychat
# скопируйте папку server/ (scp или git clone)
cd server && npm install
```

### systemd

```ini
# /etc/systemd/system/familychat-signal.service
[Unit]
Description=FamilyChat signaling
After=network.target

[Service]
Type=simple
User=www-data
WorkingDirectory=/opt/familychat/server
Environment=PORT=8080
ExecStart=/usr/bin/node server.js
Restart=always

[Install]
WantedBy=multi-user.target
```

```bash
sudo systemctl daemon-reload
sudo systemctl enable --now familychat-signal
```

### Nginx + WSS (рекомендуется)

```nginx
server {
    listen 443 ssl;
    server_name call.example.com;

    ssl_certificate     /etc/letsencrypt/live/call.example.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/call.example.com/privkey.pem;

    location /ws {
        proxy_pass http://127.0.0.1:8080;
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
        proxy_set_header Host $host;
    }

    location /health {
        proxy_pass http://127.0.0.1:8080;
    }
}
```

В `android/app/build.gradle.kts` замените:

```kotlin
buildConfigField("String", "DEFAULT_SIGNAL_URL", "\"wss://call.example.com/ws\"")
```

### Firewall

```bash
sudo ufw allow 22/tcp
sudo ufw allow 80,443/tcp
sudo ufw allow 3478/tcp
sudo ufw allow 3478/udp
sudo ufw allow 49152:65535/udp
sudo ufw enable
```

---

## 2. VPS: TURN (coturn)

```bash
sudo apt install -y coturn
sudo cp coturn/turnserver.conf /etc/turnserver.conf
# отредактируйте YOUR_VPS_PUBLIC_IP и пароль user=familychat:...
sudo sed -i 's/#TURNSERVER_ENABLED=1/TURNSERVER_ENABLED=1/' /etc/default/coturn
sudo mkdir -p /var/log/turnserver && sudo chown turnserver:turnserver /var/log/turnserver
sudo systemctl enable --now coturn
```

Проверка (с ПК):

```bash
turnutils_uclient -v -u familychat -w YOUR_PASSWORD YOUR_VPS_IP
```

В Android **Настройки** укажите:

| Поле | Пример |
|------|--------|
| TURN | `turn:YOUR_VPS_IP:3478` |
| Логин | `familychat` |
| Пароль | ваш пароль |

---

## 3. Протокол сигналинга (WebSocket JSON)

| type | Назначение |
|------|------------|
| `create` | Создать комнату, получить 6-значный код |
| `join` | `{ "code": "123456", "video": true }` |
| `offer` / `answer` | SDP |
| `ice-candidate` | ICE |
| `ringing` / `accept` / `reject` / `hangup` | Состояние звонка |

Deep link: `familychat://call/123456`

---

## 4. Сборка Android APK / AAB

1. Откройте папку `android/` в **Android Studio Ladybug+**.
2. В `app/build.gradle.kts` подставьте IP/домен VPS в `DEFAULT_*`.
3. **Build → Generate Signed Bundle/APK** (release keystore).
4. Или из терминала (после `gradle wrapper`):

```bash
cd android
./gradlew assembleRelease
# APK: app/build/outputs/apk/release/
./gradlew bundleRelease
# AAB: app/build/outputs/bundle/release/
```

### WebRTC

В проекте используется `io.getstream:stream-webrtc-android` — это **сборка Google WebRTC** (`org.webrtc.*`).  
Чтобы использовать артефакт `org.webrtc:google-webrtc:1.0.32006`, положите AAR в `app/libs/` и в `build.gradle.kts`:

```kotlin
implementation(files("libs/google-webrtc-1.0.32006.aar"))
```

---

## 5. Пошагово: первый звонок

1. Запустите signaling + coturn на VPS.
2. Установите APK на два телефона (или эмулятор + телефон).
3. Телефон A: **Создать звонок** → скопируйте ссылку `familychat://call/XXXXXX`.
4. Телефон B: введите код `XX-XX-XX` → **Позвонить** (или откройте ссылку).
5. Разрешите камеру/микрофон → после ICE — видео P2P (через TURN при жёстком NAT).

---

## 6. Порт на PC

| Вариант | Плюсы |
|---------|--------|
| **Web (React/Vite + browser WebRTC)** | Один код сигналинга, проще деплой |
| **Electron** | Нативное окно, тот же `RTCPeerConnection` |

Минимальный план веб-версии:

1. Скопировать `SignalingClient` логику на JS (`WebSocket`).
2. UI: те же 5 экранов (можно MUI).
3. `navigator.mediaDevices.getUserMedia` + `RTCPeerConnection` с теми же ICE-серверами.
4. Deep link: `https://call.example.com/join/123456` → открывает веб-клиент.

Electron = Chromium + тот же веб-клиент в `BrowserWindow`.

---

## 7. Архитектура Android

```
com.familychat/
├── ui/           # Compose экраны, Material 3, Crossfade
├── signaling/    # OkHttp WebSocket
├── webrtc/       # PeerConnection, камера, рендеры
├── utils/        # DataStore, звуки, foreground service
└── CallViewModel.kt
```

Экраны: главный → ожидание/вызов → входящий → активный звонок; настройки через шестерёнку.

---

## 8. Безопасность (production)

- Только **WSS** + **TLS** для TURN (`turns:`).
- Ограничьте coturn по IP или rate-limit.
- Коды комнат одноразовые (TTL 30 мин на сервере).
- Не храните пароли TURN в открытом виде в APK (BuildConfig — только для MVP).
