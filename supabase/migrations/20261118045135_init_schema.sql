-- PRD 11.1 테이블과 제약, PRD 11.2 RLS, 가입 시 profiles 행을 만드는 트리거.
--
-- Supabase는 public 스키마에 새로 만든 테이블과 함수의 권한을 anon·authenticated에 자동으로 줍니다.
-- 이 파일은 그 권한을 모두 회수하고, PRD 11.2에 필요한 권한만 authenticated에 다시 줍니다.

-- 테이블 ---------------------------------------------------------------------

create table public.profiles (
  id uuid primary key references auth.users (id) on delete cascade,
  nickname text,
  interests text[] not null default '{}',
  created_at timestamptz not null default now()
);

create table public.questions (
  id uuid primary key default gen_random_uuid(),
  author_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  title text not null check (char_length(title) between 5 and 80),
  interests text[] not null check (cardinality(interests) between 1 and 2),
  created_at timestamptz not null default now()
);

create table public.options (
  id uuid primary key default gen_random_uuid(),
  question_id uuid not null references public.questions (id) on delete cascade,
  position integer not null check (position between 1 and 4),
  label text not null,
  direction text not null check (direction in ('LEFT', 'RIGHT', 'UP', 'DOWN')),
  unique (question_id, position),
  -- votes·opinions의 option_id가 같은 질문의 선택지인지 확인하는 복합 FK의 대상입니다.
  unique (question_id, id)
);

create table public.votes (
  user_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  question_id uuid not null references public.questions (id) on delete cascade,
  option_id uuid not null,
  created_at timestamptz not null default now(),
  primary key (user_id, question_id),
  foreign key (question_id, option_id) references public.options (question_id, id) on delete cascade
);

create table public.skips (
  user_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  question_id uuid not null references public.questions (id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (user_id, question_id)
);

create table public.opinions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  question_id uuid not null references public.questions (id) on delete cascade,
  option_id uuid,
  body text not null check (char_length(body) between 1 and 300),
  is_anonymous boolean not null,
  created_at timestamptz not null default now(),
  -- option_id가 null이면 검사하지 않습니다 (MATCH SIMPLE).
  foreign key (question_id, option_id) references public.options (question_id, id) on delete cascade
);

-- 질문당 선택지 2개 이상 ------------------------------------------------------
-- 4개 이하는 position 1~4와 (question_id, position) unique가 막습니다.
-- 커밋할 때 검사하므로 질문과 선택지를 한 트랜잭션에서 넣어야 합니다 (create_question RPC).

create function public.check_question_min_options()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  if (select count(*) from public.options where question_id = new.id) < 2 then
    raise exception '질문에는 선택지가 2개 이상 있어야 합니다'
      using errcode = 'check_violation';
  end if;
  return null;
end;
$$;

create constraint trigger questions_min_two_options
  after insert on public.questions
  deferrable initially deferred
  for each row execute function public.check_question_min_options();

-- 가입 트리거 -----------------------------------------------------------------
-- invoker 함수입니다. auth.users에 행을 넣는 supabase_auth_admin이 profiles에 id만 넣을 수 있게
-- 권한과 정책을 최소로 줍니다.

create function public.handle_new_user()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  insert into public.profiles (id) values (new.id);
  return new;
end;
$$;

create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

revoke all on function public.check_question_min_options() from public, anon, authenticated;
revoke all on function public.handle_new_user() from public, anon, authenticated;

grant usage on schema public to supabase_auth_admin;
grant insert (id) on public.profiles to supabase_auth_admin;

-- 권한 ------------------------------------------------------------------------

revoke all on public.profiles, public.questions, public.options, public.votes, public.skips, public.opinions
  from public, anon, authenticated;

grant select on public.profiles to authenticated;
grant update (nickname, interests) on public.profiles to authenticated;
grant select, insert on public.questions, public.options, public.votes, public.skips, public.opinions
  to authenticated;

-- RLS (PRD 11.2) ---------------------------------------------------------------

alter table public.profiles enable row level security;
alter table public.questions enable row level security;
alter table public.options enable row level security;
alter table public.votes enable row level security;
alter table public.skips enable row level security;
alter table public.opinions enable row level security;

create policy profiles_insert_signup on public.profiles
  for insert to supabase_auth_admin with check (true);
create policy profiles_select_own on public.profiles
  for select to authenticated using (id = (select auth.uid()));
create policy profiles_update_own on public.profiles
  for update to authenticated
  using (id = (select auth.uid())) with check (id = (select auth.uid()));

create policy questions_select_all on public.questions
  for select to authenticated using (true);
create policy questions_insert_author on public.questions
  for insert to authenticated with check (author_id = (select auth.uid()));

create policy options_select_all on public.options
  for select to authenticated using (true);
create policy options_insert_author on public.options
  for insert to authenticated with check (
    exists (
      select 1 from public.questions q
      where q.id = question_id and q.author_id = (select auth.uid())
    )
  );

create policy votes_select_own on public.votes
  for select to authenticated using (user_id = (select auth.uid()));
create policy votes_insert_own on public.votes
  for insert to authenticated with check (user_id = (select auth.uid()));

create policy skips_select_own on public.skips
  for select to authenticated using (user_id = (select auth.uid()));
create policy skips_insert_own on public.skips
  for insert to authenticated with check (user_id = (select auth.uid()));

create policy opinions_select_own on public.opinions
  for select to authenticated using (user_id = (select auth.uid()));
create policy opinions_insert_own on public.opinions
  for insert to authenticated with check (user_id = (select auth.uid()));
