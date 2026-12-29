"""Run once from the repository root before docker compose."""
import secrets
import os
with os.fdopen(os.open(".env",os.O_CREAT|os.O_EXCL|os.O_WRONLY,0o600),"w") as env:
    for k in ["ORACLE_PASSWORD","DB_PASSWORD","ADMIN_PASSWORD","SFTP_PASSWORD","MQ_PASSWORD","WEBHOOK_SECRET","JWT_SECRET"]:
        length = 32 if k.endswith("SECRET") else 4 if k=="MQ_PASSWORD" else 12
        print(k+"=Pf9"+secrets.token_hex(length),file=env)
    print("INTEGRATIONS=false\nPF_SFTP=false\nPF_MQ=false\nMQ_LICENSE=\nWEBHOOK_URL=",file=env)
