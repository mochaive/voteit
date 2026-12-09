-- PRD 2.2, 9장, 11.3: get_voter_stats(p_question_id). VOT-31.

alter table public.profiles
  add column birth_year integer check (birth_year >= 1900),
  add column gender text check (gender in ('male', 'female', 'undisclosed')),
  add column country text check (country ~ '^[A-Z]{2}$');

grant update (birth_year, gender, country) on public.profiles to authenticated;

-- 기존 투표의 값은 null로 둡니다. 신규 투표는 등록 시점의 프로필만 담습니다.
alter table public.votes
  add column voter_birth_year integer check (voter_birth_year >= 1900),
  add column voter_gender text check (voter_gender in ('male', 'female', 'undisclosed')),
  add column voter_country text check (voter_country ~ '^[A-Z]{2}$');

create function public.snapshot_vote_demographics()
returns trigger
language plpgsql
security invoker
set search_path = ''
as $$
begin
  -- 입력값을 신뢰하지 않고 투표자 프로필 값으로 항상 덮어씁니다.
  select p.birth_year, p.gender, p.country
    into new.voter_birth_year, new.voter_gender, new.voter_country
  from public.profiles p where p.id = new.user_id;
  return new;
end;
$$;

revoke all on function public.snapshot_vote_demographics() from public, anon, authenticated;

create trigger votes_snapshot_demographics
  before insert on public.votes
  for each row execute function public.snapshot_vote_demographics();

-- 본인만 읽을 수 있는 투표로 집계하되, 개인별 데이터는 반환하지 않습니다.
create function public.get_voter_stats(p_question_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  caller uuid := auth.uid();
  author uuid;
  min_group_size constant integer := 5;
  current_year integer := extract(year from now());
begin
  if caller is null then
    raise exception '로그인이 필요합니다' using errcode = '42501';
  end if;

  select q.author_id into author from public.questions q where q.id = p_question_id;
  if not found then
    return null;
  end if;

  if author <> caller and not exists (
    select 1 from public.votes v where v.user_id = caller and v.question_id = p_question_id
  ) then
    return jsonb_build_object('locked', true);
  end if;

  return (
    with ballots as (
      select v.option_id, current_year - v.voter_birth_year as age,
        v.voter_gender as gender, v.voter_country as country
      from public.votes v
      where v.question_id = p_question_id
    ), top_countries as (
      select country, row_number() over (order by count(*) desc, country collate "C") as rank
      from ballots
      where country is not null
      group by country
      order by rank
      limit 5
    ), option_counts as (
      select g.dimension, g.key, g.sort_order, v.option_id, count(*) as n
      from ballots v
      left join top_countries c on c.country = v.country
      cross join lateral (values
        ('age',
          case when v.age <= 19 then 'teens_or_under' when v.age <= 29 then '20s'
               when v.age <= 39 then '30s' when v.age >= 40 then '40s_plus' else 'unknown' end,
          case when v.age <= 19 then 1 when v.age <= 29 then 2
               when v.age <= 39 then 3 when v.age >= 40 then 4 else 5 end),
        ('gender', coalesce(v.gender, 'unknown'),
          case v.gender when 'male' then 1 when 'female' then 2 when 'undisclosed' then 3 else 4 end),
        ('country', coalesce(c.country, case when v.country is null then 'unknown' else 'other' end),
          coalesce(c.rank, case when v.country is null then 7 else 6 end))
      ) g(dimension, key, sort_order)
      group by g.dimension, g.key, g.sort_order, v.option_id
    ), group_sizes as (
      select dimension, key, sort_order, sum(n) as participant_count
      from option_counts
      group by dimension, key, sort_order
    ), dimension_stats as (
      -- 전체 참여 수에서 보이는 그룹을 빼도 소수의 수를 알아낼 수 없도록 숨깁니다.
      select dimension,
        coalesce(sum(participant_count) filter (where participant_count < min_group_size), 0)
          between 1 and (min_group_size - 1) as hidden
      from group_sizes
      group by dimension
    )
    select jsonb_build_object('locked', false, 'dimensions', jsonb_agg(jsonb_build_object(
      'dimension', d.dimension,
      'hidden', coalesce(s.hidden, false),
      'groups', case when s.hidden then '[]'::jsonb else coalesce((
        select jsonb_agg(case when g.participant_count < min_group_size
          then jsonb_build_object('key', g.key, 'suppressed', true)
          else jsonb_build_object('key', g.key, 'participant_count', g.participant_count, 'counts', (
            select jsonb_agg(jsonb_build_object('option_id', o.id, 'count', coalesce(c.n, 0)) order by o.position)
            from public.options o
            left join option_counts c on c.dimension = g.dimension and c.key = g.key and c.option_id = o.id
            where o.question_id = p_question_id
          )) end order by g.sort_order)
        from group_sizes g where g.dimension = d.dimension
      ), '[]'::jsonb) end
    ) order by d.sort_order))
    from (values ('age', 1), ('gender', 2), ('country', 3)) d(dimension, sort_order)
    left join dimension_stats s on s.dimension = d.dimension
  );
end;
$$;

revoke all on function public.get_voter_stats(uuid) from public, anon;
grant execute on function public.get_voter_stats(uuid) to authenticated;
