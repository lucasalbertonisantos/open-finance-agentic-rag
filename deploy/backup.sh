#!/bin/sh
# Dumps the database once a day into /backups and keeps the last 7 days.
# A failed dump is logged and tried again the next day; the loop never stops.

while true; do
  file="/backups/openfinance-$(date -u +%Y-%m-%d).sql.gz"
  if pg_dump -h db -U openfinance -d openfinance -f /tmp/openfinance.sql; then
    gzip -c /tmp/openfinance.sql > "$file.tmp" && mv "$file.tmp" "$file"
    echo "Backup written: $file"
  else
    echo "Backup failed" >&2
  fi
  rm -f /tmp/openfinance.sql "$file.tmp"
  find /backups -name 'openfinance-*.sql.gz' -mtime +7 -delete
  sleep 86400
done
