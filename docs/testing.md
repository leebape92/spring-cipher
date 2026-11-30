# 테스트 가이드

## 목차

1. [검증 환경](#검증-환경)
2. [테스트 구성](#테스트-구성)
3. [JUnit 실행 방법](#junit-실행-방법)
4. [테스트 상세](#테스트-상세)
5. [JUnit으로 검증하지 않은 항목](#junit으로-검증하지-않은-항목)

## 검증 환경

| 항목 | 내용 |
|---|---|
| OS | Windows |
| IDE | Eclipse (STS) |
| 테스트 프레임워크 | JUnit 5 (`junit-jupiter`) |
| 실행 방법 | Eclipse에서 `Run As > JUnit Test` |

이 문서의 테스트는 위 환경에서 실행하고 확인한 내용입니다.

## 테스트 구성

| 파일 | 종류 | 용도 | 환경변수 필요 |
|---|---|---|---|
| `AesCryptoUtilsTest` | JUnit | AES-GCM 암복호화 동작 검증 | 불필요 |
| `AesKeyGeneratorTest` | JUnit | AES 키 생성 (콘솔 출력) | 불필요 |
| `JasyptTest` | `main()` | 설정 파일용 `ENC(...)` 암호문 생성 | 불필요 |

세 파일 모두 `src/test/java/com/example/demo/`에 있습니다.
`AesCryptoUtilsTest`는 테스트용 키를 코드 안에서 직접 만들어 쓰므로 Spring 컨텍스트와 `CRYPTO_AES_KEY` 환경변수 없이 실행됩니다.

`JasyptTest`는 JUnit 테스트가 아니라 `main()` 메서드입니다. `Run As > JUnit Test`가 아니라 **`Run As > Java Application`**으로 실행하세요.

## JUnit 실행 방법

1. 테스트 클래스를 우클릭합니다.
2. `Run As > JUnit Test`를 선택합니다.
3. 하단의 **JUnit 뷰**에서 결과를 확인합니다. 모두 통과하면 초록색 막대가 표시됩니다.

`src/test/java` 폴더를 우클릭해서 같은 방법으로 실행하면 전체 JUnit 테스트를 한 번에 돌릴 수 있습니다.

## 테스트 상세

### AesCryptoUtilsTest

테스트용 키(32바이트 0)로 `AesCryptoUtils`를 직접 생성해서 검증합니다.

| 테스트 | 검증 내용 | 기대 결과 |
|---|---|---|
| 같은 AAD로 복호화하면 원문 | `RRN_V1`로 암호화한 뒤 같은 AAD로 복호화 | 원문과 일치 |
| 다른 AAD로 복호화하면 실패 | `RRN_V1`로 암호화한 뒤 `ACCOUNT_V1`로 복호화 | 예외 발생 |
| 같은 평문도 매번 다른 암호문 | 같은 입력을 두 번 암호화 | 두 결과가 서로 다름 |
| 키가 32바이트가 아니면 생성 실패 | 16바이트 키로 생성 | `IllegalArgumentException` |

예외를 확인하는 테스트는 `try/catch`와 `fail()`을 사용합니다.
예외가 발생하지 않으면 `fail()`이 호출되어 테스트가 실패합니다.
`catch (RuntimeException e)`를 `Throwable`이나 `Error`로 바꾸면 `fail()`까지 잡아서 **항상 통과하는 테스트**가 되므로 바꾸지 마세요.

### AesKeyGeneratorTest

32바이트 랜덤 값을 Base64로 인코딩해서 콘솔에 `CRYPTO_AES_KEY=...` 형태로 출력하고, 디코딩한 길이가 32바이트인지 검증합니다.
출력된 값을 Run Configurations의 **Environment 탭**에 `CRYPTO_AES_KEY`로 등록합니다. ([environment.md](environment.md#eclipse-실행-설정) 참고)

- 실행할 때마다 **새 키**가 만들어집니다. 이미 등록한 키를 바꾸고 싶을 때만 실행하세요.
- 콘솔에 키가 출력되므로 운영용 키 생성에는 사용하지 마세요.
- 데모가 끝나면 삭제하거나 `@Disabled`를 붙여 두세요.

### JasyptTest

`Run As > Java Application`으로 실행하면 암호화한 값과 복호화한 값이 콘솔에 출력됩니다.

1. `setPassword(...)`에 마스터 키를 넣습니다. (`-Djasypt.encryptor.password` 값과 같아야 합니다.)
2. `target`에 암호화할 DB 비밀번호를 넣고 실행합니다.
3. 출력된 암호문을 `{프로필}-db.yml`의 `ENC(...)`에 넣습니다.

Jasypt는 암호화할 때마다 salt가 달라서 같은 평문도 결과가 매번 다릅니다.
이미 만든 암호문은 같은 마스터 키로 계속 복호화됩니다.

## JUnit으로 검증하지 않은 항목

아래는 JUnit 테스트가 없어서 자동으로 검증되지 않습니다. 필요하면 앱을 직접 실행해서 확인하거나 테스트를 추가하세요.

| 항목 | 설명 |
|---|---|
| `CryptoType` 길이 검증 | 주민번호 13자리, 계좌번호 10~14자리, 핸드폰번호 10~11자리 |
| `CryptoType.fromCode` | 지원하지 않는 코드(`99` 등)는 예외 |
| `CryptoService` 입력 검증 | 코드 또는 데이터 누락 시 예외, 타입 불일치 복호화 시 예외 메시지 |
| 설정 파일 로딩 | 프로필별 `{프로필}-db.yml` 로드, `ENC(...)` 복호화, `addFirst` 적용 |
| DB 연동 | 기동 로그의 Hikari 연결 (확인용 API는 없음) |

앱을 직접 실행해서 확인할 때는 아래를 보세요.

- 기동 로그에 `The following 1 profile is active: "local"`가 표시되는지
- `Failed to configure a DataSource`가 나오지 않는지 (나오면 [environment.md의 오류 해결](environment.md#오류-해결) 참고)
- 기동 로그에 Hikari 연결 관련 로그(`HikariPool-1 - Start completed.` 등)가 표시되는지

## 알려진 제한

- 로그에 민감 정보가 남지 않게 주의하세요. `AesCryptoUtils` 생성자에 디버그용 `System.out.println("key:::" ...)`가 있다면 제거하세요.
- 통합 테스트(`@SpringBootTest`)가 없어서 `EnvironmentPostProcessor`와 `ApplicationListener` 동작은 앱 실행으로만 확인할 수 있습니다.