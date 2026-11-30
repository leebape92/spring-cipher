# spring-cipher

DB 접속 정보를 `application.yml`에 두지 않고, **자바 소스 영역의 환경별 설정 파일**에서 읽어 DB를 연동하는 Spring Boot 데모 프로젝트입니다.
비밀번호는 Jasypt로 암호화(`ENC(...)`)해 두고, 애플리케이션 기동 시 복호화해서 사용합니다.
추가로 주민번호·계좌번호·전화번호 같은 업무 데이터를 타입별로 구분해 암복호화하는 모듈(`crypto`)을 포함합니다.

| 항목 | 내용 |
|---|---|
| Spring Boot | 3.4.5 |
| Java | 17 |
| 빌드 | Gradle |
| DB | MySQL |
| 암호화 | Jasypt (설정 파일), AES-256-GCM (업무 데이터) |
| 검증 환경 | Windows, Eclipse (STS), JUnit 5 |

## 문서

| 문서 | 내용 |
|---|---|
| [docs/environment.md](docs/environment.md) | 실행 환경 설정, 키 생성, 방식 전환, 오류 해결 |
| [docs/testing.md](docs/testing.md) | JUnit 테스트 구성과 실행 방법, 검증하지 않은 항목 |

## 구축 배경

금융권 프로젝트에서는 DB 정보를 `application.yml`에 그대로 두지 않는 경우가 많습니다.
이 프로젝트는 아래 두 가지를 목적으로 합니다.

1. DB 접속 정보를 **자바 패키지 경로의 파일**에서 읽는다. (`src/main/java/com/example/demo/database/`)
2. 비밀번호를 **암호화**해 두고, **실행 환경(프로필)에 맞는 DB**로 연동한다.

## 동작 흐름

스프링이 `Environment`를 준비한 직후, 빈이 만들어지기 전에 아래 작업을 수행합니다.

```
JVM 기동
  └─ Environment 준비 완료
       └─ [EnvironmentPostProcessor 또는 ApplicationListener]
            1. 마스터 키 확인          jasypt.encryptor.password
            2. 활성 프로필 확인        local / test / prod
            3. {프로필}-db.yml 로드    PropertySource 맨 뒤에 추가 (addLast)
            4. ENC(...) 값 탐지 후 복호화
            5. 복호화된 평문 값을 PropertySource 맨 앞에 추가 (addFirst)
  └─ DataSource 생성 (평문 비밀번호 사용)
```

`addFirst`를 쓰는 이유는 스프링이 설정값을 **앞에서부터** 찾기 때문입니다.
`jasyptDecryptedProperties`가 맨 앞에 있으면 `spring.datasource.password`를 조회할 때 `ENC(...)`가 아닌 복호화된 값이 먼저 반환됩니다.

DB 설정 파일은 `addLast`로 추가되므로 우선순위가 가장 낮습니다.
같은 키가 `application.yml`이나 실행 인자에 있으면 그 값이 우선합니다.

## 프로젝트 구조

```
src/main
├─ java/com/example/demo
│  ├─ SpringCipherApplication.java          실행 진입점
│  ├─ config
│  │  ├─ EnvironmentPostProcessorCustom     방법2: EnvironmentPostProcessor
│  │  └─ DatabaseEnvironmentInitializer     방법1: ApplicationListener
│  ├─ database
│  │  ├─ local-db.yml                       프로필별 DB 설정 (ENC 비밀번호)
│  │  ├─ test-db.yml
│  │  └─ prod-db.yml
│  ├─ crypto                                업무 데이터 암복호화
│  │  ├─ CryptoType                         타입 코드, AAD, 길이 검증
│  │  ├─ controller / service / dto
│  ├─ utils
│  │  ├─ JasyptUtils                        설정 파일 복호화
│  │  └─ AesCryptoUtils                     AES-GCM 암복호화
└─ resources
   ├─ application.yml
   └─ META-INF/spring.factories             방법2 등록 파일
```

## 빠른 시작

1. **프로필 지정**: `local`
2. **VM arguments**: `-Djasypt.encryptor.password=testKey`
3. **환경변수**: `CRYPTO_AES_KEY=` (Base64로 인코딩한 32바이트 키)
4. 애플리케이션을 실행하고 기동 로그에서 활성 프로필과 DB 연결(Hikari) 로그를 확인합니다.

키 생성과 Eclipse 설정 화면 기준 절차는 [docs/environment.md](docs/environment.md)를 보세요.

> 마스터 키 `testKey`는 데모용입니다. 운영에서는 환경변수나 시크릿 저장소로 주입하고 소스나 문서에 남기지 마세요.

## 설정 파일 로딩 방식 (두 가지 중 하나만 사용)

같은 동작을 하는 두 구현이 있고, **둘을 동시에 켜면 같은 작업이 두 번 실행**되므로 하나만 사용합니다.

| 구분 | 방법1 `ApplicationListener` | 방법2 `EnvironmentPostProcessor` |
|---|---|---|
| 클래스 | `DatabaseEnvironmentInitializer` | `EnvironmentPostProcessorCustom` |
| 등록 위치 | `main()`의 `app.addListeners(...)` | `META-INF/spring.factories` |
| 받는 이벤트 | `ApplicationEnvironmentPreparedEvent` | Environment 가공 전용 확장 포인트 |
| `main()`을 거치지 않는 실행 | 적용 안 됨 (테스트, WAR 배포 등) | 적용됨 |
| 권장 | 간단한 프로토타입 | **운영 권장** |

**현재 저장소의 상태는 방법1이 활성**(`main()`에서 등록, `spring.factories`는 주석 처리)입니다.
방법2로 전환하는 절차는 [docs/environment.md](docs/environment.md#방법2로-전환)에 있습니다.

## 업무 데이터 암복호화 (crypto)

주민번호, 계좌번호, 전화번호를 **타입별로 구분**해서 암복호화합니다.

| 타입 코드 | 구분 | 길이 | AAD |
|---|---|---|---|
| `01` | 주민번호 | 13자리 | `RRN_V1` |
| `02` | 계좌번호 | 10~14자리 | `ACCOUNT_V1` |
| `03` | 핸드폰번호 | 10~11자리 | `PHONE_V1` |

### 암호화 방식

- **AES-256-GCM**을 사용합니다. 암호화와 변조 검증(인증 태그)을 함께 제공합니다.
- 암호화할 때마다 **랜덤 IV(12바이트)**를 생성해 암호문 앞에 붙입니다. 같은 평문도 매번 다른 암호문이 됩니다.
- 타입 코드별 **AAD**를 넣어 암호화합니다. AAD는 암호문에 저장되지 않으며, 복호화 때 다른 타입의 AAD를 넣으면 검증에 실패합니다.
- 키는 소스에 두지 않고 환경변수 `CRYPTO_AES_KEY`로 주입합니다. 값이 없거나 32바이트가 아니면 기동 시점에 실패합니다.

저장 형식은 `Base64( IV 12바이트 + 암호문 + 인증 태그 )`입니다.

> AAD 값(`RRN_V1` 등)은 데이터가 쌓인 뒤에는 **절대 변경하면 안 됩니다.** 변경하면 기존 암호문을 복호화할 수 없습니다.

### API

| 메서드 | 경로 | 설명 |
|---|---|---|
| POST | `/api/crypto/encrypt` | 암호화 |
| POST | `/api/crypto/decrypt` | 복호화 |

요청 본문 예시입니다.

```json
{ "cryptoTypeCode": "01", "cryptoText": "1234567890123" }
```

JUnit 테스트와 검증 범위는 [docs/testing.md](docs/testing.md)를 보세요.