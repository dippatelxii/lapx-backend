# Shared by the scripts: builds the backend jar when it is missing or older than the sources.
JAR=target/lapx-backend-0.0.1-SNAPSHOT.jar
if [[ ! -f "$JAR" ]] || [[ -n "$(find src pom.xml -type f -newer "$JAR" -print -quit)" ]]; then
  echo "Building backend..."
  mvn -q -B -DskipTests package
  touch "$JAR"
fi
