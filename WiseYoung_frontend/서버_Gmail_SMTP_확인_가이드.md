# 개발서버 Gmail SMTP 설정 확인 및 해결 가이드

## 문제
로컬에서는 회원가입이 되는데, 개발서버에서 Debug APK로 테스트하면 이메일 인증이 안됨

## 원인
`application-prod.yml`에서 `EMAIL_USERNAME`과 `EMAIL_PASSWORD` 환경 변수가 필수인데, 서버에서 설정되지 않았을 가능성

## 확인 방법

### 1. 서버에 SSH 접속 후 환경 변수 확인

```bash
# 현재 환경 변수 확인
echo $EMAIL_USERNAME
echo $EMAIL_PASSWORD

# 또는
env | grep EMAIL
```

### 2. 서버 실행 프로세스 확인

```bash
# Spring Boot 프로세스 확인
ps aux | grep java | grep -v grep

# 실행 중인 프로세스의 환경 변수 확인 (PID 확인 후)
cat /proc/[PID]/environ | tr '\0' '\n' | grep EMAIL
```

### 3. 서버 로그에서 Gmail SMTP 관련 오류 확인

```bash
# 로그 확인 (서비스 이름은 실제로 확인 필요)
journalctl -u wiseyoung -n 200 | grep -i "email\|smtp\|mail\|gmail\|인증"

# 또는 로그 파일 직접 확인
tail -n 200 logs/application.log | grep -i "email\|smtp\|mail\|gmail"
```

## 해결 방법

### 방법 1: 환경 변수 설정 후 서버 재시작 (권장)

```bash
# 1. 환경 변수 설정 (현재 세션용)
export EMAIL_USERNAME="subpark12@gmail.com"
export EMAIL_PASSWORD="hfgadjzzkzaohcjc"

# 2. 환경 변수 확인
echo $EMAIL_USERNAME
echo $EMAIL_PASSWORD

# 3. 서버 재시작 (방식에 따라 다름)
# systemd 사용 시:
systemctl restart wiseyoung
# 또는
systemctl restart youth-backend

# nohup으로 실행한 경우:
# 프로세스 종료 후 다시 실행
```

### 방법 2: systemd 서비스 파일에 환경 변수 추가 (영구적)

```bash
# 서비스 파일 확인
systemctl cat wiseyoung
# 또는
cat /etc/systemd/system/wiseyoung.service

# 서비스 파일 편집
sudo systemctl edit wiseyoung

# 다음 내용 추가:
[Service]
Environment="EMAIL_USERNAME=subpark12@gmail.com"
Environment="EMAIL_PASSWORD=hfgadjzzkzaohcjc"

# systemd 재로드 및 재시작
sudo systemctl daemon-reload
sudo systemctl restart wiseyoung
```

### 방법 3: 실행 스크립트에 환경 변수 추가

```bash
# 실행 스크립트 찾기 (보통 ~/WiseYoung_backend 또는 /opt/wiseyoung)
find ~ -name "*.sh" -o -name "run*" | grep -i "wise\|youth"

# 스크립트 편집하여 환경 변수 추가
export EMAIL_USERNAME="subpark12@gmail.com"
export EMAIL_PASSWORD="hfgadjzzkzaohcjc"

# 그 다음 서버 재시작
```

## 빠른 확인 스크립트

서버에서 다음 명령어를 한 번에 실행:

```bash
echo "=== 1. 환경 변수 확인 ==="
env | grep EMAIL || echo "❌ EMAIL 환경 변수가 설정되지 않았습니다"

echo ""
echo "=== 2. Gmail SMTP 연결 테스트 ==="
telnet smtp.gmail.com 587 || echo "❌ smtp.gmail.com:587에 연결할 수 없습니다"

echo ""
echo "=== 3. 서버 로그에서 이메일 관련 오류 확인 ==="
journalctl -u wiseyoung --since "1 hour ago" | grep -i "email\|smtp\|mail" | tail -20 || \
tail -100 logs/application.log 2>/dev/null | grep -i "email\|smtp\|mail" | tail -20 || \
echo "로그 파일을 찾을 수 없습니다"
```

## 예상되는 오류 메시지

서버 로그에서 다음과 같은 오류가 보이면 환경 변수가 설정되지 않은 것입니다:

```
⚠️ Gmail SMTP 환경 변수가 설정되지 않았습니다!
⚠️ EmailService가 설정되지 않았습니다
❌ 이메일 발송에 실패했습니다
Authentication failed
```

## 확인 후 조치

1. 환경 변수 설정 후 서버 재시작
2. 로그에서 "✅ Gmail SMTP 설정 완료: subpark12@gmail.com" 메시지 확인
3. 앱에서 이메일 인증 다시 시도








