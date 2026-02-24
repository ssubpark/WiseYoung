# 🚀 AWS EC2 배포 전 점검 사항

## ⚠️ 필수 수정 사항

### 1. 🔴 CORS 설정 문제 (심각)

**현재 상태:**
- `SecurityConfig.java`에 `localhost`와 `127.0.0.1`만 허용되어 있음
- 안드로이드 앱에서 서버로 요청 시 CORS 에러 발생 가능

**수정 필요:**
```java
// src/main/java/com/example/youth/config/SecurityConfig.java
configuration.setAllowedOrigins(Arrays.asList(
    "http://localhost:8080",
    "http://127.0.0.1:8080",
    "http://EC2_퍼블릭_IP:8080",  // EC2 서버 IP 추가
    "https://your-domain.com",    // 도메인이 있다면 추가
    "*"  // 임시: 모든 Origin 허용 (보안 위험 있음, 테스트 후 제거 권장)
));
```

**권장 방법:**
- 프로덕션에서는 특정 Origin만 허용하는 것이 안전
- 안드로이드 앱의 경우 CORS가 적용되지 않지만, 웹 클라이언트를 위한 설정
- 가능하면 도메인을 사용하여 HTTPS로 설정

---

### 2. 🔴 하드코딩된 민감 정보 (보안 위험)

**문제점:**
`src/main/resources/application.yml` 파일에 하드코딩된 값들:

```yaml
# 현재 (문제 있음)
username: ${EMAIL_USERNAME:subpark12@gmail.com}  # 이메일 주소 노출
password: ${EMAIL_PASSWORD:hfgadjzzkzaohcjc}     # 비밀번호 하드코딩!
rest-api-key: ${KAKAO_REST_API_KEY:7b587003c2c00f816243e86c138e7fcb}  # API 키 하드코딩
encoding-key: ${LH_ENCODING_KEY:lPzs%2BxT8j7c%2B%2FkeCPNXvMnNsIiQo5vkcZuCk7p%2F6g%2FV%2FpntFixwv2NHVJIg3fB7XtBfSpnaaNzFVbEPArspfNQ%3D%3D}
decoding-key: ${LH_DECODING_KEY:lPzs+xT8j7c+/keCPNXvMnNsIiQo5vkcZuCk7p/6g/V/pntFixwv2NHVJIg3fB7XtBfSpnaaNzFVbEPArspfNQ==}
service-key: ${YOUTH_POLICY_SERVICE_KEY:346f78cb-6fd7-435e-af26-5a471734b3ac}
```

**수정 필요:**
- `application.yml`에서는 기본값 제거
- 모든 민감 정보는 환경 변수로만 설정
- `application-prod.yml`은 이미 올바르게 설정되어 있음 ✅

---

### 3. 🔴 API 보안 설정 (모든 엔드포인트가 공개)

**현재 상태:**
- `SecurityConfig.java`에서 모든 API가 `permitAll()`로 설정
- 인증 없이 모든 기능 접근 가능

**프로덕션 배포 시:**
- Firebase 인증 기반 JWT 토큰 검증 필요
- 최소한 사용자 정보 수정, 북마크 등은 인증 필수

**임시 해결책:**
- 일단 배포 후 점진적으로 인증 추가
- 하지만 최소한 관리자 API는 보호 필요

---

### 4. 🟡 데이터베이스 연결 설정

**현재 상태:**
- `application-prod.yml`: `jdbc:mariadb://localhost:3306/wise_young`
- EC2 서버 내부에서 MariaDB를 실행하는 경우 `localhost`가 맞음 ✅
- 별도 RDS나 외부 DB를 사용하는 경우 URL 수정 필요

**확인 사항:**
- EC2 서버에 MariaDB가 설치되어 있는지 확인
- 또는 AWS RDS MariaDB를 사용할 계획인지 확인
- DB 포트(3306)가 방화벽에서 차단되어 있는지 확인 (보안 그룹 설정)

---

### 5. 🟡 HTTPS 설정 부재

**현재 상태:**
- HTTP만 설정 (포트 8080)
- Play Store 배포 시 HTTPS 권장 (필수는 아님)

**권장 사항:**
- Let's Encrypt 무료 SSL 인증서 사용
- Nginx 리버스 프록시로 HTTPS 설정
- 또는 AWS Load Balancer + SSL 인증서 사용

**임시:**
- HTTP로 먼저 배포 가능 (테스트 단계)
- 프로덕션에서는 HTTPS 필수 권장

---

### 6. 🟡 에러 메시지 노출

**현재 상태:**
`application-prod.yml`:
```yaml
server:
  error:
    include-message: always
    include-binding-errors: always
```

**문제점:**
- 상세한 에러 메시지가 클라이언트에 노출
- 보안상 민감한 정보 유출 가능

**수정 권장:**
```yaml
server:
  error:
    include-message: never  # 또는 on-param (개발 시에만)
    include-binding-errors: never
    include-stacktrace: never
```

---

### 7. 🟡 Firebase 설정 파일

**확인 사항:**
- `firebase-admin.json` 파일이 서버에 배포되는지 확인
- `.gitignore`에 포함되어 있어 Git으로 배포되지 않음
- 서버에 별도로 업로드 필요

**배포 방법:**
1. SCP/WinSCP로 `firebase-admin.json` 파일을 서버에 업로드
2. 경로: `/home/[user]/wiseyoung-backend/src/main/resources/firebase-admin.json`
3. 또는 JAR 빌드 시 포함하도록 설정 (보안 주의)

---

### 8. 🟡 환경 변수 설정

**필수 환경 변수 확인:**
EC2 서버에 다음 환경 변수들이 모두 설정되어 있는지 확인:

```bash
# 데이터베이스
DB_USERNAME=wiseyoung
DB_PASSWORD=[실제 비밀번호]

# 이메일
EMAIL_HOST=smtp.gmail.com
EMAIL_PORT=587
EMAIL_USERNAME=[이메일 주소]
EMAIL_PASSWORD=[앱 비밀번호]

# 공공데이터 API
LH_SERVICE_KEY=[키]
LH_ENCODING_KEY=[키]
LH_DECODING_KEY=[키]
LH_RENTAL_NOTICE_SERVICE_KEY=[키]
LH_RENTAL_NOTICE_ENCODING_KEY=[키]
LH_RENTAL_NOTICE_DECODING_KEY=[키]

# 청년정책 API
YOUTH_POLICY_SERVICE_KEY=[키]

# 카카오맵 API
KAKAO_REST_API_KEY=[키]

# Gemini API
ENCRYPTION_KEY=[암호화 키]
GEMINI_API_KEY=[암호화된 API 키]
```

**설정 방법:**
- `/etc/environment` 파일에 추가
- 또는 systemd 서비스 파일에 `Environment=` 설정
- 또는 `.env` 파일 사용 (애플리케이션에서 로드)

---

### 9. 🟡 서버 포트 및 방화벽

**확인 사항:**
- EC2 보안 그룹에서 포트 8080 허용 여부
- 인바운드 규칙: TCP 8080 포트 열기
- 소스: `0.0.0.0/0` (모든 IP) 또는 특정 IP만 허용

**권장 설정:**
- 프로덕션: Nginx 리버스 프록시 사용 (포트 80/443)
- Spring Boot는 내부 포트(8080)만 열고, 외부 접근은 Nginx를 통해

---

### 10. 🟡 로깅 설정

**현재 상태:**
`application-prod.yml`:
```yaml
logging:
  level:
    root: INFO
    com.example.youth: INFO
```

**권장 사항:**
- 로그 파일 경로 설정
- 로그 로테이션 설정 (파일 크기/일수 제한)
- 민감한 정보(비밀번호, 토큰 등) 로깅 금지

---

## ✅ 이미 잘 설정된 것들

1. ✅ `application-prod.yml`의 JPA `ddl-auto: validate` 설정
2. ✅ `application-prod.yml`의 `show-sql: false` 설정
3. ✅ 환경 변수 사용 구조 (일부 하드코딩 제외)
4. ✅ `.gitignore`에 Firebase 및 민감 파일 제외 설정
5. ✅ 프로덕션용 로깅 레벨 설정

---

## 📋 배포 전 체크리스트

### 필수 작업
- [ ] CORS 설정에 EC2 서버 IP/도메인 추가
- [ ] `application.yml`에서 하드코딩된 API 키/비밀번호 제거
- [ ] EC2 보안 그룹에서 포트 8080 허용
- [ ] 환경 변수 모두 설정
- [ ] `firebase-admin.json` 파일 서버에 업로드
- [ ] MariaDB 설치 및 데이터베이스 생성
- [ ] 데이터베이스 마이그레이션 (테이블 생성)

### 권장 작업
- [ ] HTTPS 설정 (SSL 인증서)
- [ ] Nginx 리버스 프록시 설정
- [ ] 에러 메시지 노출 제한 (`include-message: never`)
- [ ] API 인증 추가 (최소한 관리자 API)
- [ ] 로그 파일 설정 및 로테이션
- [ ] 자동 백업 스크립트 설정
- [ ] 모니터링 도구 설정

### 선택 작업
- [ ] 도메인 연결
- [ ] AWS RDS 사용 (별도 DB 서버)
- [ ] CI/CD 파이프라인 구축
- [ ] 로드 밸런서 설정

---

## 🚨 즉시 조치 필요 (배포 전)

1. **CORS 설정 수정** - 안드로이드 앱 연동을 위해 필수
2. **하드코딩된 비밀번호/API 키 제거** - 보안상 필수
3. **EC2 보안 그룹 포트 오픈** - 서버 접근을 위해 필수
4. **환경 변수 설정** - 애플리케이션 실행을 위해 필수
5. **Firebase 설정 파일 업로드** - Firebase 기능 사용을 위해 필수

---

## 📝 참고 문서

- `HTTPS_설정_가이드.md` - HTTPS 설정 방법
- `실제_서버_배포_가이드.md` - 서버 배포 상세 가이드
- `API_키_보안_가이드.md` - API 키 보안 관리
- `점검_체크리스트.md` - 전체 점검 항목


