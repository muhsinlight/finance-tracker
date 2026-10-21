do $$
begin
	if exists (
		select 1
		from users
		group by lower(btrim(email))
		having count(*) > 1
	) then
		raise exception 'cannot lowercase emails: duplicate addresses differ only by case';
	end if;
end $$;

update users
set email = lower(btrim(email));

create unique index users_email_lower_unique on users (lower(email));
