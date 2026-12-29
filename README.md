# dagong-auth

맛다공·여다공 공통 계정 및 SSO 서버. 다공 공통 관리자 화면([dagong-admin](https://github.com/DanielKim84/dagong-admin))의 로그인도 맡습니다. 프런트는 React + TypeScript, 백엔드는 Java 21 / Spring Boot입니다.

계정과 OAuth 인가 정보는 JDBC로 읽고 저장하며, DB 구조와 칼럼 설명은 Flyway SQL에서 관리합니다.

## 작업 규칙

코딩 스타일과 서식 도구는 맛다공 저장소의 [코딩 스타일](https://github.com/DanielKim84/matdagong/blob/main/docs/coding-style.md)을 따릅니다. AI 도구 지침은 [AGENTS.md](AGENTS.md)에 있습니다.

공통 계정에서 사용하는 다공 브랜드는 [브랜드 D 가이드](frontend/public/assets/brand/README.md)를 따릅니다. Claude Code도 `CLAUDE.md` → `AGENTS.md`를 통해 같은 가이드를 읽습니다.

## 구조

```text
dagong-auth/
├─ backend/
│  ├─ build.gradle
│  └─ src/
│     ├─ main/
│     │  ├─ java/com/dagong/auth/
│     │  │  ├─ account/     공통 계정·소셜 연결·서비스 가입·계정 상태 확인
│     │  │  ├─ admin/       다공 관리자용 API: 로그인 확인·관리자 이름(AdminSessionController), 처리자 이름·사용자 관리(계정 조회·이메일로 찾기·조치 이력·막기·풀기·관리자 권한 주기·빼기, AdminAccountController → AdminAccountService)
│     │  │  ├─ device/      한 기기 로그인(맛다공): 기기 쿠키·종류, 인가 기록과 기기 연결, 로그아웃된 기기 안내
│     │  │  ├─ security/    보안 필터 체인(SecurityConfig), 토큰 확인(인가 기록 ActiveAuthorizationValidator·지금도 관리자인지 ActiveAdminValidator), 클라이언트 등록·토큰 클레임(ClientRegistrationConfig), 서명 키(SigningKeyConfig), 만료된 인가 기록 정리(ExpiredAuthorizationCleanup), 로그인·세션 컨트롤러
│     │  │  └─ web/         API 오류를 한국어 ProblemDetail로 바꾸는 처리기
│     │  └─ resources/
│     │     ├─ application.yml
│     │     └─ db/migration/
│     └─ test/            Flyway 스키마, 토큰 발급·관리자 토큰 확인 규칙, 사용자 관리, 인가 기록 정리 검증(루트 `.env`가 있으면 Neon 테스트 DB `dagong_auth_test`, 없으면 내장 PostgreSQL)
├─ frontend/
│  ├─ src/
│  │  ├─ main.tsx       React 시작
│  │  ├─ App.tsx
│  │  ├─ pages/LoginPage.tsx
│  │  ├─ adminLogin.ts  관리자 화면 로그인인지(?service=admin)
│  │  ├─ components/    DagongIntro, SocialLoginButton, LoginError, DeviceConfirm, MatdagongMark, AdminMark, AuthToast
│  │  └─ styles/login.css
│  ├─ public/assets/
│  │  ├─ brand/        다공 공통 브랜드 D: 로고·심볼·아이콘·가이드
│  │  └─ matdagong-symbol.png, login-bibimbap.jpg   로그인 화면에서 쓰는 맛다공 세로 로고와 음식 사진
│  └─ package.json
├─ .run/               공유 IntelliJ 실행 구성
├─ build.gradle        루트 집계
├─ settings.gradle
└─ gradlew.bat
```

frontend/index.html은 React 진입 HTML이며 화면 코드는 LoginPage.tsx에 있습니다. 공통 다공 앱에 등록할 아이콘은 `frontend/public/assets/brand/app-icon-upload.png`를 사용합니다.

## 다공 공통 브랜드

2026-11-17 선택한 D2를 **D안**으로 확정했습니다. 다공은 맛다공·여다공을 운영하는 상위 브랜드입니다. 공통 계정에는 다공의 단정한 프레임 심볼과 `dagong` 워드마크를 사용하고, 개별 서비스의 아이콘·로고·캐릭터는 각 서비스에서 관리합니다.

- 자산과 상세 사용 규칙의 기준 위치: [frontend/public/assets/brand/](frontend/public/assets/brand/README.md)
- 전체 구성: [브랜드 보드](frontend/public/assets/brand/brand-guide.png)
- 밝은 배경용 [가로 로고](frontend/public/assets/brand/brand-logo.png), 어두운 배경용 [반전 로고](frontend/public/assets/brand/brand-logo-inverse.png), [독립 심볼](frontend/public/assets/brand/brand-symbol.png)
- 공통 계정용 [아이콘 원본](frontend/public/assets/brand/app-icon.png), 250KB 제한 [업로드용 아이콘](frontend/public/assets/brand/app-icon-upload.png) — 512×512 PNG, 203,000바이트

기준 색상은 차콜 `#20252B`, 코랄 `#EF365B`, 흰색 `#FFFFFF`입니다. 로고 주변 여백·배경별 사용·업로드 절차는 상세 가이드에서 관리합니다. 임시 다운로드 경로나 다른 저장소에 있는 복사본을 원본으로 참조하지 않습니다.

2026-11-24 로그인 화면을 맛다공 UI 보드 02(02-02~02-04)에 맞춰 바꿨습니다. 로그인 화면 위쪽은 D안 가로 로고(`brand/brand-logo.png`)이고, 로그인 오류·다른 기기 확인 화면은 맛다공 세로 로고(`assets/matdagong-symbol.png`, 맛다공 투명 입체 심볼 `brand-symbol-3d.png` 복사본)를 씁니다. 관리자 화면 로그인의 오류 화면만 맛다공 로고 대신 D안 가로 로고 아래 "관리자"를 둡니다(`AdminMark`, 2026-12-18). 아래 음식 사진 `assets/login-bibimbap.jpg`는 보드 02-02에서 잘라 쓴 시안용 생성 이미지이며 출시 전에 확정 사진으로 바꿉니다. 개발용 Kakao Developers·네이버 개발자 센터 앱 등록과 키 설정은 끝났습니다(방법은 맛다공 `docs/home-development-setup.md`, 배포 주소가 정해지면 콜백 주소만 더함). 이 적용 상태가 바뀌면 이 절과 상세 가이드를 함께 갱신합니다.

## 처음 실행

> 회사·집 등 여러 PC에서 맛다공과 함께 개발할 때는 이 절 대신 **[개발 환경 설정 통합 안내](https://github.com/DanielKim84/matdagong/blob/main/docs/home-development-setup.md)** (`C:\workspace\dagong-matdagong\docs\home-development-setup.md`)를 따릅니다. 아래는 이 저장소만 단독으로 띄울 때의 참고입니다.

1. IntelliJ에서 루트 build.gradle을 다시 불러옵니다. Java SDK는 21입니다.
2. Node.js 24.22.1 이상(24 LTS 계열)을 설치하고 frontend 폴더에서 npm ci를 실행합니다. 사용할 버전은 `frontend/.nvmrc`에 기록합니다.
3. 공통 개발 환경 안내의 공유 Neon DB를 사용하고 루트의 `.env`를 `.env.example`에서 복사해 DB 접속 정보, 고유한 서명 키 비밀번호, 카카오 REST API 키·Client Secret, 네이버 Client ID·Secret을 설정합니다. Kakao Developers·네이버 개발자 센터에서 로그인을 켜고 아래 Redirect URI를 등록합니다. 그 비밀번호로 로컬 서명 키를 한 번 생성합니다.

   ```text
   http://localhost:5840/login/oauth2/code/kakao
   http://localhost:5840/login/oauth2/code/naver
   ```

   ```powershell
   New-Item -ItemType Directory "$env:USERPROFILE\.dagong-auth" -Force
   $keyPassword = Read-Host "AUTH_KEYSTORE_PASSWORD"
   keytool -genkeypair -alias dagong-auth-signing -keyalg RSA -keysize 2048 -storetype PKCS12 -keystore "$env:USERPROFILE\.dagong-auth\auth-signing.p12" -storepass $keyPassword -keypass $keyPassword -dname "CN=Dagong Auth Development" -validity 3650
   ```

   최초 실행 시 Flyway가 최초 구조(V1)와 그 뒤 버전을 순서대로 적용합니다.
4. Gradle 창에서 backend → Tasks → application → bootRun을 실행합니다.
   터미널에서는 루트에서 .\gradlew.bat :backend:bootRun 을 실행합니다. 인증 API는 4840 포트에서 시작합니다.
5. React 화면 개발 서버를 실행한 뒤 http://localhost:5840/login 에 접속합니다.

processResources가 React 빌드를 자동 실행하고 결과를 backend/build/resources/main/static/auth에 포함합니다. IntelliJ Java 클래스 직접 실행보다 Gradle bootRun을 권장합니다. 직접 실행 시에는 먼저 :backend:classes를 실행하고 backend 모듈 classpath를 사용하세요.

백엔드 테스트는 루트 `.env`에 `DB_URL`이 있으면 같은 Neon 서버의 테스트 전용 DB `dagong_auth_test`(스키마 `test_auth`)를 씁니다(2026-12-16). 회사 PC는 관리자 권한 때문에 내장 PostgreSQL이 뜨지 않아서입니다. 개발 DB(`dagong_auth_dev`)는 건드리지 않습니다. `.env`가 없거나 `-PembeddedDb`를 붙이면 내장 PostgreSQL을 내려받아 실행하므로 Docker나 공유 DB가 필요 없습니다. React 빌드를 건너뛰려면 루트에서 `.\gradlew.bat :backend:test -x buildFrontend`를 실행합니다.

## 화면 개발

프로젝트 루트 또는 frontend에서 npm run dev 실행 후 http://localhost:5840/login 접속합니다. React 화면 수정은 즉시 반영됩니다.
화면은 5840, 인증 API 서버는 4840에서 실행합니다. Vite가 OAuth 요청과 카카오·네이버 callback 경로를 인증 API 서버로 전달합니다. Kakao Developers의 callback 주소는 http://localhost:5840/login/oauth2/code/kakao 입니다.

## 배포

frontend에서 npm ci 실행 후 루트에서 .\gradlew.bat :backend:bootJar 실행.
backend/build/libs/dagong-auth.jar에 React 빌드가 포함됩니다.
Dockerfile도 이 JAR를 사용합니다. 로컬 화면 개발에는 Vite 서버(5840)를 사용하며, 통합 JAR는 자체 정적 화면도 제공합니다.
프런트 빌드 결과를 src/main/resources에 수동 복사하지 않습니다.

## 현재 기능 범위

- React 로그인 화면(보드 02-02~02-04): 다공 로고·제목·설명과 카카오·네이버 버튼·음식 사진, 로그인 실패(`?error`) 때 따로 된 오류 화면, 한 기기 로그인 확인 화면.
- 카카오·네이버 OAuth2 로그인은 공통 계정을 생성하거나 기존 계정에 연결합니다(`SocialOAuth2UserService`, `social_identities.provider_cd`는 `KAKAO`·`NAVER`). 같은 사람이라도 제공자가 다르면 다른 계정이고, 이메일로 계정을 합치지 않습니다. 키는 루트 `.env`(`KAKAO_*`, `NAVER_*`)에 설정하고, 각 Developers 콘솔에 Redirect URI `http://localhost:5840/login/oauth2/code/kakao`·`.../naver`를 등록해야 실제 인증할 수 있습니다.
- 맛다공 가입 상태 API(`GET /api/v1/matdagong/membership`)는 연결된 소셜 제공자 코드를 `loginProviders`로(설정의 연결된 계정 표시), 마지막 로그인 때 받은 프로필 사진 주소를 `profileImageUrl`로 함께 돌려줍니다.
- 받는 소셜 정보는 별명과 프로필 사진(선택 동의)뿐입니다. 카카오는 `application.yml`의 scope(`profile_nickname`·`profile_image`)만 동의 화면에 나오고(Developers 동의항목도 둘 다 "선택 동의"), 네이버는 Developers의 제공 정보 선택에서 별명·프로필 사진을 고릅니다. 사진 주소는 https로 맞춰 `social_identities.profile_img_url`에 로그인마다 새로 저장하고, 기본 사진이거나 동의하지 않으면 비웁니다. 맛다공은 가입할 때 이 사진을 한 번 내려받아 자기 프로필 사진으로 저장합니다.
- Apple 로그인은 아이폰 앱을 출시할 때 iOS에서만 보이게 붙일 예정이라 지금은 버튼을 두지 않습니다. 맛다공은 `/auth/callback`에서 인가 코드를 토큰으로 교환하고 서비스 가입 또는 홈으로 이어집니다.
- /login?error, /login?logout 안내를 React 상태로 표시합니다.
- **한 기기 로그인(맛다공)**: 계정마다 휴대폰 1대·PC 1대까지 맛다공에 로그인할 수 있습니다(`device` 패키지). 설정 `dagong.auth.single-device-login`(환경 변수 `AUTH_SINGLE_DEVICE_LOGIN`, 기본 켜짐)으로 켜고 끕니다. 운영은 켜 둔 채로 두고, 개발 PC에서 같은 계정으로 여러 브라우저·기기를 시험할 때만 끕니다(`.env`에 `AUTH_SINGLE_DEVICE_LOGIN=false`). 기기는 인증 서버가 심는 쿠키 `dagong_device`로, 종류는 User-Agent로 나눕니다(태블릿은 휴대폰).
  - `SingleDeviceLoginFilter`가 맛다공 인가 요청(`/oauth2/authorize?client_id=맛다공`)마다 같은 종류의 다른 기기에 로그인이 남았는지 봅니다. 남았으면 로그인 화면 `?device-confirm=MOBILE|PC`로 보내 "다른 휴대폰에서 로그인되어 있어요"를 묻고, 계속(`POST /auth/device/confirm`)하면 그 기기의 맛다공 인가 기록(`oauth2_authorization`)을 지우며, 취소(`POST /auth/device/cancel`)하면 SSO 세션을 끊고 처음 로그인 화면으로 돌아갑니다.
  - 어느 인가 기록이 어느 기기의 것인지는 `matdagong_device_logins`에 남깁니다(`DeviceTrackingAuthorizationService`가 인가 코드를 저장할 때). 로그인 중인지는 그 인가 기록의 access token이 만료 전인지로 봅니다.
  - 로그아웃된 기기는 `matdagong_device_signouts`에 남고, 그 기기가 로그인 화면을 열면 `GET /auth/device/notice`로 "다른 기기에서 로그인되어 이 기기는 로그아웃됐어요"를 한 번 보여 줍니다.
  - 인증 서버 API(맛다공 가입 상태 등)는 인가 기록이 지워진 토큰을 401로 거부합니다(`ActiveAuthorizationValidator`). 맛다공 서버(`matdagong-api`)의 API는 서명만으로는 알 수 없으므로, `ActiveLoginFilter`가 API 요청을 처리하기 전에 `GET /api/v1/matdagong/session`(DB에 쓰지 않는 확인 주소, 계정 차단도 함께 확인)으로 로그인 중인지 묻고 끝난 토큰은 401로 막습니다. 답을 토큰별로 30초 기억하므로 다른 기기 로그인 뒤 최대 30초쯤은 이전 기기 요청이 통과할 수 있습니다. 맛다공 화면은 앱으로 돌아올 때 가입 상태를 한 번 물어 마지막 접속 시각을 남기고, 로그인이 끝났으면 바로 다시 로그인합니다.
  - 사용자가 직접 로그아웃하면(`POST /auth/session/clear?endDeviceLogin=true`) 이 기기의 맛다공 인가 기록도 지워, 다른 기기에서 로그인할 때 묻지 않습니다. 여다공 등 다른 client의 로그인에는 영향이 없습니다.
- 계정·소셜 연결·서비스 이용 현황·관리자 조치·권한·OAuth 인가/동의 저장소는 Flyway 스크립트로 관리합니다.
- 개발 OAuth client는 둘이고 모두 Authorization Code + PKCE 공개 클라이언트입니다: 맛다공 화면 `matdagong-web-dev`(redirect_uri 기본값 http://localhost:5845/auth/callback), 다공 관리자 화면 `dagong-admin-web`(http://localhost:5842/auth/callback).
- client 설정은 `application.yml`의 `dagong.auth.matdagong-client-id`·`matdagong-redirect-uri`, `dagong.auth.admin-client-id`·`admin-redirect-uri`로 바꿀 수 있습니다. 설정한 redirect URI와 access token 수명은 서버 시작 시 개발용 client 항목에 반영됩니다.
- **다공 관리자 로그인**(2026-12-17): 관리자 화면 client로 받은 인가 요청은 로그인 화면에 `?service=admin`을 붙여 보내고, 로그인 화면은 "관리자 화면에 들어가요 · 관리자로 등록된 계정만 들어갈 수 있어요"를 보여 줍니다(`DagongIntro`, 문구만 바뀜). 소셜 로그인이 실패해도 세션에 저장된 인가 요청이 관리자 화면 client의 것이면 오류 화면 주소에 `service=admin`을 이어 붙여(`SecurityConfig.loginFailureHandler`) 오류 화면도 관리자용 표시를 씁니다. 한 기기 로그인 규칙은 맛다공 client에만 걸려 관리자 화면에는 걸리지 않습니다.
  - 관리자 API(`/api/v1/admin/**`)는 `SecurityConfig.adminApiSecurityFilterChain`이 관리자 화면 client가 audience에 있고 `roles`에 `ADMIN`이 있는 토큰만 받습니다. 맛다공 앱 토큰은 관리자 API에서, 관리자 토큰은 맛다공 API에서 audience가 달라 401입니다.
  - 토큰 안의 `roles`는 발급할 때 값이므로, 관리자 API는 요청마다 토큰 주인이 지금도 막히지 않은 관리자인지 DB로 확인합니다(`SecurityConfig.adminTokenValidator` → `ActiveAdminValidator` → `ActiveAccountChecker.isActiveAdmin`, 2026-12-18). 사용자 관리에서 권한을 빼거나 다공 전체를 막으면, 그 관리자가 들고 있던 토큰은 만료 전이라도 모든 관리자 API(막기·권한 주기 포함)에서 바로 401입니다.
  - `GET /api/v1/admin/session`: 관리자 서버(dagong-admin)와 맛다공 서버의 관리자 API가 요청마다 묻는 로그인 확인(DB에 쓰지 않음). 위의 토큰 확인을 통과하면 204, 아니면 401입니다. `GET /api/v1/admin/me`: 관리자 화면 위쪽에 보일 이름. `GET /api/v1/admin/accounts/names?ids=`: 서비스 DB에 UUID로만 남은 처리자의 이름(한 번에 100명까지).
  - 사용자 관리(2026-12-18, `AdminAccountController`·`AdminAccountService`): `GET /api/v1/admin/accounts?ids=`(로그인 방법·가린 이메일·막힌 범위·막은 시각·막은 이유·마지막 로그인·관리자 여부), `GET /api/v1/admin/accounts/search?email=`(가입할 때 적은 이메일 일부로 맛다공 계정 찾기), `GET /api/v1/admin/accounts/{id}/actions?codes=GRANT_ADMIN,REVOKE_ADMIN&cursor=`(조치 이력: 고른 종류만 서버가 걸러 최근 순서로 20줄씩 `{ items: [{ actionCd, adminId, actionAt }], nextCursor }`로 줌. `cursor`는 앞 묶음의 `nextCursor`(조치 시각·조치 ID, 첫 묶음은 비움)이고 `nextCursor`가 null이면 끝. `codes`가 없거나 틀렸거나 위치가 틀리면 400. 관리자 화면 처리 내역은 관리자 권한 주기·빼기만 받음, 2026-12-22), `POST /api/v1/admin/accounts/{id}/block`(`scope` MATDAGONG·ALL, 이유 필수)·`/unblock`, `PUT`·`DELETE /api/v1/admin/accounts/{id}/admin`(관리자 권한 주기·빼기). 내 계정·관리자 계정은 막지 못하고 내 권한은 빼지 못합니다. 막기는 관리자 서버가 이곳 다음에 맛다공 서버에도 맡깁니다.
- access token 수명 기본값은 30분(`PT30M`)입니다. 브라우저 공개 클라이언트에는 refresh token을 발급하지 않으므로, 개발 PC에서만 `.env`의 `AUTH_ACCESS_TOKEN_TTL`(ISO-8601, 예: `PT8H`)로 늘립니다.
- access token에는 client_id를 audience로, `account_roles`의 활성 권한(ADMIN, SUPER_TASTER)을 `roles` 클레임으로 넣습니다.
- 맛다공 가입 API는 RS256 서명·issuer·audience(맛다공 client_id)를 JwtDecoder에서 검증합니다. audience가 맞지 않거나 없는 토큰은 401입니다. 오류 응답은 ProblemDetail이며 `detail`에 한국어 문구를 담습니다.
- 다공 전체가 막힌 계정(`accounts.user_st` BLOCKED)은 카카오·네이버 로그인, SSO 세션으로 받는 인가 코드, 토큰 발급, 맛다공 가입 API(`/api/v1/matdagong/membership`)에서 모두 거부합니다. 이미 발급된 access token은 만료 전까지 서명상 유효하므로, 이 서버의 API와 맛다공 서버의 로그인 확인(`/api/v1/matdagong/session`)이 계정 상태를 따로 확인합니다. 맛다공만 막힌 계정(`account_services` BLOCKED)도 맛다공 로그인 확인에서 막혀, 로그인 중이던 기기가 30초 안에 끊깁니다. 다공 계정 전체 탈퇴는 아직 없습니다(쓰지 않던 탈퇴 상태·칼럼과 기간 막기 칼럼은 2026-12-18에 지웠고, 그 기능을 만들 때 설계에 맞춰 다시 넣음).
- 만료된 인가 기록(`oauth2_authorization`, 인가 코드·access token이 모두 만료되고 한 시간이 지난 행)과 그 기록을 잃은 맛다공 기기 로그인은 매일 새벽 4시 35분에 지웁니다(`ExpiredAuthorizationCleanup`).
- 맛다공 가입(`POST /api/v1/matdagong/membership`)은 `agreed: true`(만 14세 이상 확인 · 이용약관 · 개인정보 처리방침 동의, 맛다공 가입 1단계의 필수 동의 세 줄)가 없으면 400으로 거부하고, 동의한 때를 `account_services.terms_agree_dt`에 남깁니다(`V1_4`, 2026-12-29). 다시 가입하면 그때로 바뀝니다.
- 맛다공 가입 취소(`DELETE /api/v1/matdagong/membership`, 맛다공 탈퇴의 마지막 단계)는 `account_services`의 맛다공 행을 `WITHDRAWN`으로 바꾸고, 이 계정이 맛다공 client로 받은 로그인 기록(`oauth2_authorization`)을 지웁니다. 공통 계정·소셜(카카오·네이버) 연결·다른 서비스의 로그인 기록·동의 기록은 남기며, 다시 로그인하면 맛다공 가입부터 다시 합니다.
- 클라이언트·인가·동의 저장소는 PostgreSQL을 사용합니다. 개발용 RSA 서명 키는 사용자 홈의 PKCS12 파일에서 읽으므로 재시작 뒤에도 같은 키로 토큰을 검증할 수 있습니다.
- 운영 배포에서는 `AUTH_KEYSTORE_PATH`와 `AUTH_KEYSTORE_PASSWORD`를 운영 비밀 관리 체계에 맞게 설정해야 합니다.

## DB 경계

공통 인증 서버만 dagong_auth DB에 접근합니다. 맛다공·여다공은 공통 사용자 ID와 인증 서버가 발급한 토큰으로 연동합니다.

## 여러 PC에서 공유 개발 DB 사용

다른 PC에서 이어서 설정할 때는 [개발 환경 설정 통합 안내](https://github.com/DanielKim84/matdagong/blob/main/docs/home-development-setup.md)를 따라갑니다. 회사 컴퓨터의 비밀 파일을 복사할 필요가 없습니다.

Flyway는 Spring Boot에 연결한 데이터베이스 마이그레이션 도구입니다. Git은 SQL 파일을 보관하고, Flyway는 앱 시작 시 `backend/src/main/resources/db/migration`에서 아직 적용하지 않은 버전을 순서대로 실행합니다. 적용 기록은 `flyway_schema_history`에서 확인합니다. 이미 적용된 SQL은 수정하지 않고 새 버전 파일을 추가합니다.

회사와 집에서 같은 테스트 데이터를 이어서 사용하도록 Neon 무료 프로젝트 `dagong`의 개발 데이터베이스를 연결했습니다. 프로젝트는 싱가포르 리전이고, DB는 `dagong_auth_dev`, 앱 계정은 모든 PC가 함께 쓰는 `dagong_auth_app`입니다. Spring Boot와 Flyway가 사용하는 직접 연결 주소는 다음과 같습니다. 각 PC의 루트 `.env`에 접속 정보를 설정하고, 실제 비밀번호는 Git에 올리지 않습니다.

```text
DB_URL=jdbc:postgresql://<Neon 직접 연결 호스트>:5432/dagong_auth_dev?sslmode=require
DB_USERNAME=dagong_auth_app
DB_PASSWORD=<Neon에서 받은 앱 계정 비밀번호>
```

각 PC의 비밀 값은 해당 PC에서 직접 설정합니다. 회사 PC의 `.env`나 Neon 자격 증명 다운로드 파일을 Git에 추가하거나 채팅에 붙여 넣지 않습니다. PC마다 DB 계정을 따로 만들지 않습니다(테이블 소유자가 달라지면 Flyway 마이그레이션이 실패). `.env` 작성 방법은 위 통합 안내를 참고합니다.

기존 원격 DB에 연결하면 Flyway가 적용을 마친 버전은 건너뜁니다. 2026-12-16 운영 전에 그동안의 마이그레이션을 최초 구조 하나(`V1__initial_auth_schema.sql`)로 합쳐 버전 번호를 1부터 다시 시작했습니다. 새 파일 번호 규칙은 맛다공 [코딩 스타일](https://github.com/DanielKim84/matdagong/blob/main/docs/coding-style.md#5-java-backend)의 "Flyway" 한 곳에 있고, 어느 변경이 어느 파일인지는 여기에만 번호로 적습니다.

- `V1_1`: 계정 조치 이력(`account_admin_actions`)에 관리자 권한 주기·빼기(GRANT_ADMIN·REVOKE_ADMIN)를 더함(2026-12-18).
- `V1_2`: 쓰지 않던 탈퇴 상태·칼럼(`del_req_dt`·`del_dt`, DELETION_PENDING·DELETED)과 기간 막기 칼럼(`block_end_dt`), 쓰지 않던 조치 값을 지우고, 처리한 관리자 `admin_id`를 UUID로 바꿈(2026-12-18). 지우기 전에 값이 남아 있으면 한국어 오류로 멈춰 데이터가 지워지지 않습니다.
- `V1_3`: 계정 조치 이력을 (조치 시각, 조치 ID) 순서로 나눠 읽도록 색인을 `idx_account_admin_actions_user_dt_id`(`user_id, action_dt DESC, action_id DESC`)로 바꿈(2026-12-22).

Neon 연결 문자열은 TLS를 요구하며, 개발용 테스트 데이터만 저장합니다.

## 계정 데이터

- `accounts`: 공통 사용자 UUID, 선택 이메일, 계정 상태(ACTIVE·BLOCKED), 마지막 로그인 시각, 다공 전체를 막은 시각·이유를 보관합니다. 이메일 없이 소셜 계정을 만들 수 있습니다.
- `social_identities`: 제공자와 제공자 사용자 ID를 연결합니다. 같은 제공자 계정은 한 계정에만 연결되며, 다른 제공자는 별도 계정으로 가입할 수 있습니다.
- `account_admin_actions`: 관리자 막기·풀기(맛다공만이면 `svc_cd` MATDAGONG, 다공 전체면 NULL)와 관리자 권한 주기·빼기 이력입니다. 처리한 관리자는 `admin_id`(계정 UUID)로 남습니다. 다공 관리자 "사용자 관리"가 씁니다. 맛다공 안의 처리(사진 가리기·신고 처리 등) 기록은 맛다공 DB에 남습니다.
- `account_services`: 계정의 맛다공·여다공별 가입·탈퇴(WITHDRAWN)·막힘(BLOCKED, 다공 관리자 "맛다공만 막기") 상태와 마지막 이용 시각을 기록합니다. 다공 관리자 "사용자 관리"가 막힌 범위를 이 표에서 읽습니다. 지금은 맛다공만 기록하며, 여다공 가입은 이후에 연결합니다.
- `account_roles`: 관리자(ADMIN)·슈퍼 맛객(SUPER_TASTER) 권한과 부여·회수 이력을 보관합니다. 토큰 발급 시 활성 권한을 읽으며, ADMIN이 있어야 다공 관리자에 들어갈 수 있습니다. 권한은 다공 관리자 "사용자 관리"에서 주고 뺍니다(처음 관리자 한 명만 DB에 직접 넣음).
- `oauth2_registered_client`, `oauth2_authorization`, `oauth2_authorization_consent`: 서비스 클라이언트, 발급된 인가·토큰 상태, 사용자 동의를 저장해 서버 재시작 뒤에도 SSO 상태를 유지합니다. 만료된 인가 기록은 매일 새벽 지웁니다.
- 향후 본인 확인을 위해 전화번호와 CI 해시 필드를 비워 두었습니다. 본인 확인 연동이나 CI 값 저장은 현재 활성화되지 않았습니다. CI 원문은 저장하지 않습니다.

이메일은 선택 연락처이며 로그인 식별자가 아니므로, 같은 이메일을 가진 소셜 계정도 별도 계정으로 만들 수 있습니다. 한 공통 계정이 두 서비스 모두에 가입하면 `account_services`에 서비스별 행이 각각 생깁니다. 테이블·칼럼 설명은 PostgreSQL `COMMENT` 메타데이터에 기록됩니다.
