# 실행 환경 설정

## 목차

1. [요구 사항](#요구-사항)
2. [설정 값 한눈에 보기](#설정-값-한눈에-보기)
3. [Eclipse 실행 설정](#eclipse-실행-설정)
4. [키 준비](#키-준비)
5. [프로필별 DB 설정 파일](#프로필별-db-설정-파일)
6. [방법2로 전환](#방법2로-전환)
7. [오류 해결](#오류-해결)

## 요구 사항

| 항목 | 버전 |
|---|---|
| JDK | 17 |
| Gradle | Eclipse Buildship 연동 (프로젝트 import 시 자동 구성) |
| MySQL | 접속 가능한 인스턴스 (기본 설정은 `localhost:3306/test`) |
| IDE | Eclipse (STS) |

이 문서는 **Windows + Eclipse 환경에서 실행하고 JUnit으로 검증한 내용**만 다룹니다.

## 설정 값 한눈에 보기

| 이름 | 종류 | 용도 | 예시 |
|---|---|---|---|
| `spring.profiles.active` | Spring Boot 탭 > Profile | 읽을 DB 설정 파일 결정 | `local` |
| `jasypt.encryptor.password` | VM argument | 설정 파일의 `ENC(...)` 복호화 마스터 키 | `-Djasypt.encryptor.password=testKey` |
| `CRYPTO_AES_KEY` | 환경변수 | 업무 데이터 AES 키 (Base64, 32바이트) | `rYn3...=` (직접 생성) |

두 키는 **서로 다른 용도**이므로 다른 값을 쓰세요.
`CRYPTO_AES_KEY`는 Spring이 `crypto.aes.key`로 자동 매핑하므로 `application.yml`에 적을 필요가 없습니다.

## Eclipse 실행 설정

`프로젝트 우클릭 > Run As > Run Configurations > Spring Boot App > 프로젝트 선택`

| 탭 | 항목 | 값 |
|---|---|---|
| Spring Boot | Profile | `local` |
| Arguments | VM arguments | `-Djasypt.encryptor.password=testKey` |
| Environment | New | Name `CRYPTO_AES_KEY` / Value (아래에서 생성한 키) |

## 키 준비

### AES 키 (`CRYPTO_AES_KEY`)

32바이트 랜덤 값을 Base64로 인코딩한 문자열(44글자)입니다.

**방법 A. JUnit으로 생성 (프로젝트 내)**

`src/test/java/com/example/demo/AesKeyGeneratorTest.java`를 JUnit으로 실행하면 콘솔에 `CRYPTO_AES_KEY=...`가 출력됩니다.

**방법 B. Windows PowerShell**

```powershell
$b = New-Object byte[] 32
(New-Object Security.Cryptography.RNGCryptoServiceProvider).GetBytes($b)
[Convert]::ToBase64String($b)
```

주의할 점입니다.

- 키는 소스, `application.yml`, Git에 넣지 않습니다.
- 키를 잃어버리면 그 키로 암호화한 데이터는 복구할 수 없습니다.
- 환경마다 키가 다르면 환경 간에 암호문을 옮겨서 복호화할 수 없습니다.
- 채팅, 이슈, 문서 등에 한 번이라도 노출된 키는 실제 데이터에 쓰지 마세요.

### 설정 파일 비밀번호 암호문 (`ENC(...)`)

`src/test/java/com/example/demo/JasyptTest.java`는 JUnit이 아니라 `main()` 메서드입니다.
`Run As > Java Application`으로 실행하면 암호문이 로그에 출력됩니다.

1. `setPassword(...)`에 마스터 키를 넣습니다. (`-Djasypt.encryptor.password`와 **같은 값**)
2. `target`에 암호화할 DB 비밀번호를 넣고 실행합니다.
3. 출력된 값을 DB 설정 파일에 `ENC(출력값)`으로 넣습니다.

```yaml
password: ENC(H0ACLo2FmMwValO+Kt82HA==)
```

> 이 암호문은 마스터 키가 `testKey`일 때만 풀립니다. 마스터 키가 다르면 복호화가 실패합니다.
> Jasypt는 암호화할 때마다 salt가 달라 같은 평문도 결과가 매번 다르며, 이전에 만든 암호문도 같은 마스터 키로 계속 복호화됩니다.

## 프로필별 DB 설정 파일

경로는 `src/main/java/com/example/demo/database/`이고 파일명 규칙은 `{프로필}-db.yml`입니다.

| 프로필 | 파일 |
|---|---|
| `local` (기본값) | `local-db.yml` |
| `test` | `test-db.yml` |
| `prod` | `prod-db.yml` |

- 프로필을 지정하지 않으면 `local`이 사용됩니다.
- 프로필을 여러 개 지정하면(`local,debug`) **첫 번째 값**으로 파일을 찾습니다.
- 새 환경을 추가하려면 같은 규칙으로 `{프로필}-db.yml`을 만들면 됩니다.

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/test?serverTimezone=UTC
    driver-class-name: com.mysql.cj.jdbc.Driver
    username: root
    password: ENC(암호문)
```

`ENC(...)`로 감싼 값은 모두 자동으로 복호화됩니다. 비밀번호 외의 값도 감쌀 수 있습니다.

## 방법2로 전환

`EnvironmentPostProcessor` 방식으로 바꾸는 절차입니다.

1. `src/main/resources/META-INF/spring.factories`의 주석(`#`)을 제거합니다.
   ```
   org.springframework.boot.env.EnvironmentPostProcessor=com.example.demo.config.EnvironmentPostProcessorCustom
   ```
2. `SpringCipherApplication.main()`을 원래대로 되돌립니다.
   ```java
   public static void main(String[] args) {
       SpringApplication.run(SpringCipherApplication.class, args);
   }
   ```
3. `DatabaseEnvironmentInitializer.java`를 삭제합니다. (`main()`의 `import`도 함께 제거해야 컴파일됩니다.)

하나만 활성화해야 합니다. 둘 다 켜면 yml 소스가 두 번 추가되고 복호화도 두 번 실행됩니다.

## 오류 해결

### `Failed to configure a DataSource: url attribute is not specified`

DB 설정 파일이 `Environment`에 추가되지 않았다는 뜻입니다. 아래 순서로 확인하세요.

1. **마스터 키**: VM arguments에 `-Djasypt.encryptor.password=...`가 있는지 확인합니다. 값이 없으면 현재 구현은 **설정 파일을 읽기 전에 조용히 종료**합니다.
2. **등록 여부**: 방법1(`main()`의 `addListeners`)과 방법2(`spring.factories`) 중 하나가 실제로 활성화되어 있는지 확인합니다.
3. **파일 위치**: `{프로필}-db.yml`이 출력 폴더(예: `bin/main/com/example/demo/database/`)에 복사되어 있는지 확인합니다. 파일이 없으면 `resource.exists()`가 false가 되어 조용히 건너뜁니다.
4. **프로필 이름**: 실행 로그의 `The following 1 profile is active: "local"`와 파일명이 일치하는지 확인합니다.

### `crypto.aes.key` 관련 `Could not resolve placeholder`

`CRYPTO_AES_KEY` 환경변수가 없습니다. Run Configurations의 Environment 탭에 추가하세요.

### `AES-256 키는 32바이트여야 합니다`

키의 길이가 맞지 않습니다. 복사할 때 끝의 `=`가 잘렸거나 공백이 섞이지 않았는지 확인하고, 위 방법으로 새로 생성하세요.

### `Jasypt Decryption Failed for property: ...`

마스터 키가 암호문을 만들 때 쓴 키와 다릅니다. `-Djasypt.encryptor.password` 값을 확인하세요.

### `Illegal base64 character`

`CRYPTO_AES_KEY` 값이나 복호화 API에 보낸 암호문이 Base64 형식이 아닙니다.