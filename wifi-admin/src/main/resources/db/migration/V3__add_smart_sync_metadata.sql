alter table wifi_configuration
    add column last_checked_at timestamp with time zone;

alter table wifi_configuration
    add column last_changed_at timestamp with time zone;

alter table wifi_configuration
    add column last_updated_by varchar(40);

alter table wifi_configuration
    add column config_hash varchar(64);

update wifi_configuration
set last_checked_at = last_synced_at,
    last_changed_at = last_synced_at,
    last_updated_by = 'SCHEDULER',
    config_hash = 'legacy';

alter table wifi_configuration
    alter column last_checked_at set not null;

alter table wifi_configuration
    alter column last_changed_at set not null;

alter table wifi_configuration
    alter column last_updated_by set not null;

alter table wifi_configuration
    alter column config_hash set not null;

alter table cpe_inventory
    add column next_sync_at timestamp with time zone;

update cpe_inventory
set next_sync_at = last_sync_success_at;

create index idx_cpe_inventory_due
    on cpe_inventory (enabled, next_sync_at, sync_priority, cpe_id);
