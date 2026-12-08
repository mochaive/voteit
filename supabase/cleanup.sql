-- 시연 전 데이터 정리 (#12). 담당: 정근주
--
-- 테이블 구조, 함수, RLS는 그대로 두고 행만 지웁니다.
--   - 질문, 선택지, 투표, 건너뛰기, 의견을 모두 지웁니다.
--   - 계정(auth.users)과 프로필(닉네임, 관심사)은 남깁니다. 다시 로그인할 필요가 없습니다.
-- 실행: Supabase 대시보드 → SQL Editor에 이 파일 전체를 붙여 넣고 Run.
-- 다시 채우려면 이어서 supabase/seed.sql을 실행합니다.
--
-- 주의: 되돌릴 수 없습니다. 팀원이 만든 질문과 기록도 함께 지워집니다.

begin;

truncate table
  public.opinions,
  public.votes,
  public.skips,
  public.options,
  public.questions;

commit;

-- 계정까지 모두 지우려면 위 대신 아래를 실행합니다. 모든 사용자가 다시 가입해야 합니다.
-- profiles와 위 테이블의 행은 auth.users를 지우면 함께 지워집니다 (on delete cascade).
--
-- delete from auth.users;
