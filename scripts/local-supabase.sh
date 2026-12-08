#!/bin/sh
# 로컬 Supabase를 최소 구성으로 띄우고, DB 테스트를 돌린 뒤 seed를 넣습니다.
# 사용: VOTEIT_DEMO_PASSWORD=<로컬용 비밀번호> scripts/local-supabase.sh
# 필요: Docker, Supabase CLI. 원격 DB에는 아무것도 하지 않습니다.
set -eu
cd "$(dirname "$0")/.."

: "${VOTEIT_DEMO_PASSWORD:?VOTEIT_DEMO_PASSWORD에 로컬 시연 계정 비밀번호를 넣어 주세요}"

supabase start -x studio,storage-api,realtime,imgproxy,edge-runtime,logflare,vector,mailpit,postgres-meta,supavisor
supabase db reset --local --no-seed
supabase test db --local

{
  printf "set voteit.demo_password = '%s';\n" "$VOTEIT_DEMO_PASSWORD"
  cat supabase/seed.sql
} | docker exec -i supabase_db_voteit psql -q -U postgres -d postgres -v ON_ERROR_STOP=1

anon_key=$(supabase status -o env | sed -n 's/^ANON_KEY="\{0,1\}\([^"]*\)"\{0,1\}$/\1/p')
cat <<EOF

local.properties에 넣을 값 (에뮬레이터 기준):
supabase.url=http://10.0.2.2:54321
supabase.anonKey=$anon_key
voteit.real=auth,feed,result,question,opinion,profile

데이터 연결 테스트:
SUPABASE_TEST_URL=http://127.0.0.1:54321 SUPABASE_TEST_ANON_KEY=$anon_key ./gradlew testDebugUnitTest -Pvoteit.integration
EOF
