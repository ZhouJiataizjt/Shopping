#!/usr/bin/env bash
# 在服务器项目根目录执行：bash deploy/deploy.sh
set -euo pipefail

project_dir="$(cd "$(dirname "$0")/.." && pwd)"
export MAVEN_OPTS='-Xms64m -Xmx256m -Dfile.encoding=UTF-8'
mvn -B -ntp -f "$project_dir/pom.xml" clean package

# 保留上一版 WAR，便于出现问题时回退。
if [ -f /var/lib/tomcat9/webapps/ROOT.war ]; then
    install -m 600 /var/lib/tomcat9/webapps/ROOT.war /var/cache/course-env/shop-previous.war
fi

systemctl stop tomcat9
# 仅清理 Tomcat 的 ROOT 应用，不触碰项目源码或数据库。
python3 - <<'PY'
from pathlib import Path
import shutil

for path in [
    Path("/var/lib/tomcat9/webapps/ROOT"),
    Path("/var/lib/tomcat9/work/Catalina/localhost/ROOT")
]:
    if path.exists():
        assert path.name == "ROOT" and not path.is_symlink()
        shutil.rmtree(path)
PY

install -o tomcat -g tomcat -m 640 "$project_dir/target/shop.war" /var/lib/tomcat9/webapps/ROOT.war
systemctl start tomcat9
echo "WAR 已部署，请检查网站与服务日志。"
