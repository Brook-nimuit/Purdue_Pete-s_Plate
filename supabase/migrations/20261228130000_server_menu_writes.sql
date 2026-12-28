-- Allow the server-only secret key to replace shared menu cache rows.

grant select, insert, update, delete on public.menu_periods to service_role;
grant select, insert, update, delete on public.menu_items to service_role;
