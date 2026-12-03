#!/bin/sh
# Dumps the database once a day into /backups and keeps the last 7 days there. When
# BACKUP_S3_BUCKET is set, it also copies each dump to that S3 bucket, under daily/, so the
# backups survive the loss of the server.
# A failed step is logged and tried again the next day; the loop never stops.

while true; do
  name="openfinance-$(date -u +%Y-%m-%d).sql.gz"
  file="/backups/$name"
  if pg_dump -h db -U openfinance -d openfinance -f /tmp/openfinance.sql; then
    gzip -c /tmp/openfinance.sql > "$file.tmp" && mv "$file.tmp" "$file"
    echo "Backup written: $file"
    if [ -n "${BACKUP_S3_BUCKET:-}" ]; then
      if aws s3 cp "$file" "s3://$BACKUP_S3_BUCKET/daily/$name" --only-show-errors; then
        echo "Backup copied to s3://$BACKUP_S3_BUCKET/daily/$name"
      else
        echo "Backup copy to S3 failed" >&2
      fi
    fi
  else
    echo "Backup failed" >&2
  fi
  rm -f /tmp/openfinance.sql "$file.tmp"
  find /backups -name 'openfinance-*.sql.gz' -mtime +7 -delete
  sleep 86400
done
