-- دالة مساحة قاعدة البيانات (تتنفذ مرة واحدة من SQL Editor في سوبابيز)
-- بترجّع المساحة المستخدمة بالبايت + حجم كل جدول، ومسموح للـanon ينفذها
-- عشان شاشة الإعدادات في التطبيق تقدر تقراها بالمفتاح العام بس.
create or replace function public.of_db_usage()
returns jsonb
language sql
security definer
set search_path = public
as $$
  select jsonb_build_object(
    'used_bytes', pg_database_size(current_database()),
    'tables', coalesce((
      select jsonb_agg(jsonb_build_object('name', s.relname, 'bytes', s.sz) order by s.sz desc)
      from (
        select c.relname, pg_total_relation_size(c.oid) as sz
        from pg_class c
        join pg_namespace n on n.oid = c.relnamespace
        where n.nspname = 'public' and c.relkind = 'r'
      ) s
    ), '[]'::jsonb)
  );
$$;

grant execute on function public.of_db_usage() to anon, authenticated;

notify pgrst, 'reload schema';
