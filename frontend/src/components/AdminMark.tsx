const ASSET_BASE = `${import.meta.env.BASE_URL}assets/`;

/**
 * 관리자 화면 로그인의 오류 화면 위쪽 표시입니다: 다공 D 가로 로고 아래 "관리자". 관리자 로그인은 맛다공 로그인이 아니므로
 * 맛다공 세로 로고(MatdagongMark) 대신 씁니다.
 */
export default function AdminMark() {
  return (
    <div className="admin-mark">
      <img src={`${ASSET_BASE}brand/brand-logo.png`} width="2172" height="724" alt="dagong" />
      <b>관리자</b>
    </div>
  );
}
