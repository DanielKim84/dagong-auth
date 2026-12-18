// 관리자 화면(dagong-admin)에서 온 로그인이면 인증 서버가 로그인 화면 주소(SecurityConfig.loginEntryPoint)와
// 소셜 로그인 실패 주소(SecurityConfig.loginFailureHandler)에 ?service=admin을 붙여 보냅니다. 화면 문구·로고만 바꾸는 값입니다.
export const IS_ADMIN_LOGIN = new URL(window.location.href).searchParams.get("service") === "admin";
