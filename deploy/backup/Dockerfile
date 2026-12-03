# PostgreSQL client tools, to dump the database, and the AWS CLI, to copy the dumps to S3
FROM pgvector/pgvector:0.8.0-pg17
RUN apt-get update \
	&& apt-get install -y --no-install-recommends awscli \
	&& rm -rf /var/lib/apt/lists/*
COPY backup.sh /backup.sh
ENTRYPOINT ["sh", "/backup.sh"]
