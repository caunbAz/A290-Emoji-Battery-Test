#!/usr/bin/env bash
set -Eeuo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

source "$ROOT_DIR/ci/config.env"

PASS=0
FAIL=0
SKIP=0

section() {
  echo
  echo "========================================"
  echo "$1"
  echo "========================================"
}

pass() {
  echo "  ✅ $1"
  PASS=$((PASS + 1))
}

fail() {
  echo "  ❌ $1"
  FAIL=$((FAIL + 1))
}

skip() {
  echo "  ⏭️  $1"
  SKIP=$((SKIP + 1))
}

get_changed_files() {
  local base="${GITHUB_BASE_SHA:-}"

  if [[ "${CI_CHECKER_MODE:-}" == "pre-commit" ]]; then
    git diff --cached --name-only --diff-filter=ACMR
    return
  fi

  if [[ -n "$base" ]]; then
    git diff --name-only --diff-filter=ACMR "$base"...HEAD
    return
  fi

  if git rev-parse --verify "origin/${BASE_BRANCH}" >/dev/null 2>&1; then
    git diff --name-only --diff-filter=ACMR "origin/${BASE_BRANCH}"...HEAD
    return
  fi

  git diff --name-only --diff-filter=ACMR HEAD~1...HEAD 2>/dev/null || true
}

CHANGED_FILES=()
while IFS= read -r line; do
  [[ -n "$line" ]] && CHANGED_FILES+=("$line")
done < <(get_changed_files)

ANDROID_MANIFEST_FILE="app/src/main/AndroidManifest.xml"
if [[ ! -f "$ANDROID_MANIFEST_FILE" ]]; then
  FOUND_MANIFEST="$(find "$ROOT_DIR" -type d -name build -prune -o -type f -name "AndroidManifest.xml" -print | head -n 1)"
  if [[ -n "$FOUND_MANIFEST" ]]; then
    ANDROID_MANIFEST_FILE="${FOUND_MANIFEST#"$ROOT_DIR"/}"
  fi
fi

resolve_application_file() {
  local manifest="$1"
  [[ -f "$manifest" ]] || return 1

  local app_name
  app_name=$(awk '/<application([ >]|$)/{flag=1} flag && /android:name[ ]*=/{print; exit}' "$manifest" \
    | sed -E 's/.*android:name="([^"]*)".*/\1/')
  [[ -z "$app_name" ]] && return 1

  local class_fqcn="$app_name"
  if [[ "$app_name" == .* || "$app_name" != *.* ]]; then
    local namespace
    namespace=$(grep -E '^\s*namespace\s*=' "$GRADLE_FILE" | head -1 | sed -E 's/.*"(.*)".*/\1/')
    [[ -z "$namespace" ]] && return 1
    if [[ "$app_name" == .* ]]; then
      class_fqcn="${namespace}${app_name}"
    else
      class_fqcn="${namespace}.${app_name}"
    fi
  fi

  local class_path="${class_fqcn//./\/}"
  local module_src_main
  module_src_main="$(dirname "$manifest")"

  local candidate
  for candidate in \
    "$module_src_main/java/${class_path}.kt" \
    "$module_src_main/java/${class_path}.java" \
    "$module_src_main/kotlin/${class_path}.kt"
  do
    if [[ -f "$ROOT_DIR/$candidate" ]]; then
      echo "$candidate"
      return 0
    fi
  done

  return 1
}

MY_APPLICATION_FILE=""
RESOLVED_MY_APPLICATION_FILE="$(resolve_application_file "$ANDROID_MANIFEST_FILE" || true)"
if [[ -n "$RESOLVED_MY_APPLICATION_FILE" ]]; then
  MY_APPLICATION_FILE="$RESOLVED_MY_APPLICATION_FILE"
fi

section "1. Forbidden folders (keystore, cpp)"

FORBIDDEN_FOUND=0

for file in "${CHANGED_FILES[@]}"; do
  for pattern in "${FORBIDDEN_PATTERNS[@]}"; do
    if [[ "$file" == $pattern ]]; then
      echo "  ❌ Forbidden path: $file"
      FORBIDDEN_FOUND=1
    fi
  done
done

if [[ "$FORBIDDEN_FOUND" -eq 0 ]]; then
  pass "No keystore/ or cpp/ files detected"
else
  fail "keystore/ or cpp/ files must not be pushed to git"
fi

section "2. Release placeholder values"

if [[ ! -f "$GRADLE_FILE" ]]; then
  skip "Gradle file not found: $GRADLE_FILE"
else
  VERSION_NAME=$(grep -E '^\s*versionName\s*=' "$GRADLE_FILE" | head -1 | sed -E 's/.*"(.*)".*/\1/' || true)

  if [[ -z "$VERSION_NAME" ]]; then
    skip "Could not determine versionName"
  elif [[ "$VERSION_NAME" == "1.0.0" ]]; then
    skip "versionName is 1.0.0 (default) — placeholder checks skipped"
  else
    PLACEHOLDER_FOUND=0

    if [[ -f "$STRINGS_FILE" ]]; then
      if grep -Eq "name=\"fb_app_id\"[^>]*>${PLACEHOLDER_FB_APP_ID}<" "$STRINGS_FILE"; then
        echo "  ❌ fb_app_id is still the placeholder value ($PLACEHOLDER_FB_APP_ID)"
        PLACEHOLDER_FOUND=1
      else
        echo "  ✅ fb_app_id has been updated"
      fi

      if grep -Eq "name=\"fb_client_token\"[^>]*>${PLACEHOLDER_FB_CLIENT_TOKEN}<" "$STRINGS_FILE"; then
        echo "  ❌ fb_client_token is still the placeholder value ($PLACEHOLDER_FB_CLIENT_TOKEN)"
        PLACEHOLDER_FOUND=1
      else
        echo "  ✅ fb_client_token has been updated"
      fi
    else
      echo "  ❌ Missing $STRINGS_FILE"
      PLACEHOLDER_FOUND=1
    fi

    if [[ -f "$MY_APPLICATION_FILE" ]]; then
      if grep -Fq "AdjustConfig(true, \"${PLACEHOLDER_ADJUST_TOKEN}\")" "$MY_APPLICATION_FILE"; then
        echo "  ❌ Adjust token is still the placeholder value ($PLACEHOLDER_ADJUST_TOKEN)"
        PLACEHOLDER_FOUND=1
      else
        echo "  ✅ Adjust token has been updated"
      fi
    else
      echo "  ❌ Missing $MY_APPLICATION_FILE"
      PLACEHOLDER_FOUND=1
    fi

    PRODUCT_BLOCK=$(awk -v flavor="$PRODUCT_FLAVOR" '
      $0 ~ "create\\(\"" flavor "\"\\)" { flag=1 }
      flag { print }
      flag && /^[[:space:]]*}[[:space:]]*$/ { exit }
    ' "$GRADLE_FILE")

    if [[ -z "$PRODUCT_BLOCK" ]]; then
      echo "  ❌ Could not find '$PRODUCT_FLAVOR' flavor block in $GRADLE_FILE"
      PLACEHOLDER_FOUND=1
    elif echo "$PRODUCT_BLOCK" | grep -Fq "manifestPlaceholders[\"ad_app_id\"] = \"${PLACEHOLDER_AD_APP_ID}\""; then
      echo "  ❌ ad_app_id for '$PRODUCT_FLAVOR' flavor is still the AdMob test id"
      PLACEHOLDER_FOUND=1
    else
      echo "  ✅ ad_app_id for '$PRODUCT_FLAVOR' flavor has been updated"
    fi

    if [[ ! -d "$AD_CONFIG_DIR" ]]; then
      echo "  ❌ Missing $AD_CONFIG_DIR"
      PLACEHOLDER_FOUND=1
    else
      AD_UNIT_TEST_FOUND=0
      while IFS= read -r hit; do
        [[ -z "$hit" ]] && continue
        echo "  ❌ AdMob test ad unit id still in use: $hit"
        AD_UNIT_TEST_FOUND=1
      done < <(grep -rn --include="*.kt" --include="*.java" --include="*.xml" -F "$PLACEHOLDER_TEST_AD_UNIT_PREFIX" "$AD_CONFIG_DIR" || true)

      if [[ "$AD_UNIT_TEST_FOUND" -eq 0 ]]; then
        echo "  ✅ No AdMob test ad unit IDs detected in $AD_CONFIG_DIR"
      else
        PLACEHOLDER_FOUND=1
      fi

      AD_UNIT_EMPTY_FOUND=0
      while IFS= read -r hit; do
        [[ -z "$hit" ]] && continue
        echo "  ❌ Empty/blank AdMob ad unit id: $hit"
        AD_UNIT_EMPTY_FOUND=1
      done < <(grep -rnE --include="*.kt" --include="*.java" --include="*.xml" '\badUnit[[:space:]]*=[[:space:]]*"[[:space:]]*"' "$AD_CONFIG_DIR" || true)

      if [[ "$AD_UNIT_EMPTY_FOUND" -eq 0 ]]; then
        echo "  ✅ No empty/blank AdMob ad unit ids detected in $AD_CONFIG_DIR"
      else
        PLACEHOLDER_FOUND=1
      fi
    fi

    if [[ "$PLACEHOLDER_FOUND" -eq 0 ]]; then
      pass "No placeholder values detected for versionName=$VERSION_NAME"
    else
      fail "Placeholder values still present for versionName=$VERSION_NAME"
    fi
  fi
fi

section "3. MainActivity — checkUpdate() called once"

if [[ ! -f "$MAIN_ACTIVITY_FILE" ]]; then
  FOUND_MAIN_ACTIVITY="$(find "$ROOT_DIR" -type d -name build -prune -o -type f -name "$(basename "$MAIN_ACTIVITY_FILE")" -print | head -n 1)"
  if [[ -n "$FOUND_MAIN_ACTIVITY" ]]; then
    MAIN_ACTIVITY_FILE="${FOUND_MAIN_ACTIVITY#"$ROOT_DIR"/}"
  fi
fi

if [[ ! -f "$MAIN_ACTIVITY_FILE" ]]; then
  skip "MainActivity file not found: $MAIN_ACTIVITY_FILE"
else
  if grep -Fq 'AppUpdateManager.getInstance(this).checkUpdateApp(this)' "$MAIN_ACTIVITY_FILE"; then
    CALL_COUNT=$(grep -n 'checkUpdate()' "$MAIN_ACTIVITY_FILE" | grep -v 'fun checkUpdate' | wc -l | tr -d ' ' || true)
    if [[ "$CALL_COUNT" -eq 1 ]]; then
      pass "checkUpdate() is called exactly once"
    else
      fail "checkUpdate() must be called exactly once when entering the activity (found $CALL_COUNT call sites)"
    fi
  else
    fail "checkUpdateApp(this) call not found in $MAIN_ACTIVITY_FILE"
  fi
fi

# Returns the body of a top-level (4-space indented) function in
# $SPLASH_ACTIVITY_FILE, from its "fun <name>(" line to its closing brace.
find_function_body() {
  local fn="$1"
  awk -v fn="$fn" '
    $0 ~ ("fun[ ]+" fn "\\(") { flag=1 }
    flag { print }
    flag && /^    }[[:space:]]*$/ { exit }
  ' "$SPLASH_ACTIVITY_FILE"
}

# Recursively checks whether calling $fn eventually calls initAds(),
# directly or through wrapper functions, up to $depth levels deep.
resolve_calls_init_ads() {
  local fn="$1"
  local depth="$2"

  [[ "$fn" == "initAds" ]] && return 0
  [[ "$depth" -le 0 ]] && return 1

  local body
  body=$(find_function_body "$fn")
  [[ -z "$body" ]] && return 1

  if echo "$body" | grep -Eq '\binitAds\(\)'; then
    return 0
  fi

  local calls
  calls=$(echo "$body" | grep -oE '\b[A-Za-z_][A-Za-z0-9_]*\(\)' | sed -E 's/\(\)$//' | sort -u | grep -v -x "$fn" || true)

  local c
  for c in $calls; do
    if resolve_calls_init_ads "$c" $((depth - 1)); then
      return 0
    fi
  done

  return 1
}

section "4. SplashActivity — requestUmp() completed before initAds()"

if [[ ! -f "$SPLASH_ACTIVITY_FILE" ]]; then
  FOUND_SPLASH_ACTIVITY="$(find "$ROOT_DIR" -type d -name build -prune -o -type f -name "$(basename "$SPLASH_ACTIVITY_FILE")" -print | head -n 1)"
  if [[ -n "$FOUND_SPLASH_ACTIVITY" ]]; then
    SPLASH_ACTIVITY_FILE="${FOUND_SPLASH_ACTIVITY#"$ROOT_DIR"/}"
  fi
fi

if [[ ! -f "$SPLASH_ACTIVITY_FILE" ]]; then
  skip "SplashActivity file not found: $SPLASH_ACTIVITY_FILE"
else
  # Scope the check to the body of $SPLASH_ENTRY_FUNCTION — the entry point
  # where requestUmp() must be awaited before initAds() (directly or via
  # wrapper functions called after the await point) runs.
  UPDATE_UI_BLOCK=$(awk -v fn="$SPLASH_ENTRY_FUNCTION" '
    $0 ~ ("fun[ ]+" fn "\\(") { flag=1 }
    flag { print }
    flag && /^    }[[:space:]]*$/ { exit }
  ' "$SPLASH_ACTIVITY_FILE")

  if [[ -z "$UPDATE_UI_BLOCK" ]]; then
    fail "Could not find ${SPLASH_ENTRY_FUNCTION}() in $SPLASH_ACTIVITY_FILE"
  else
    UI_LINES=()
    while IFS= read -r line; do
      UI_LINES+=("$line")
    done <<< "$UPDATE_UI_BLOCK"

    REQUEST_UMP_IDX=-1
    for i in "${!UI_LINES[@]}"; do
      if [[ "${UI_LINES[$i]}" == *'requestUmp()'* && "${UI_LINES[$i]}" != *'fun requestUmp'* ]]; then
        REQUEST_UMP_IDX=$i
        break
      fi
    done

    if [[ "$REQUEST_UMP_IDX" -eq -1 ]]; then
      fail "requestUmp() is not called from ${SPLASH_ENTRY_FUNCTION}() in $SPLASH_ACTIVITY_FILE"
    else
      # Locate the point where the await guarding requestUmp() completes —
      # either the closing ")" of an awaitAll(...) call, or a ".await()" on
      # the requestUmp() call line itself.
      POST_AWAIT_IDX=-1
      AWAIT_ALL_IDX=-1

      for i in "${!UI_LINES[@]}"; do
        if [[ "${UI_LINES[$i]}" == *'awaitAll('* ]]; then
          AWAIT_ALL_IDX=$i
          break
        fi
      done

      if [[ "$AWAIT_ALL_IDX" -ge 0 && "$AWAIT_ALL_IDX" -le "$REQUEST_UMP_IDX" ]]; then
        indent=$(echo "${UI_LINES[$AWAIT_ALL_IDX]}" | sed -E 's/[^ ].*$//')
        for ((i = AWAIT_ALL_IDX + 1; i < ${#UI_LINES[@]}; i++)); do
          if [[ "${UI_LINES[$i]}" == "${indent})" ]]; then
            POST_AWAIT_IDX=$((i + 1))
            break
          fi
        done
      elif [[ "${UI_LINES[$REQUEST_UMP_IDX]}" == *'.await()'* ]]; then
        POST_AWAIT_IDX=$((REQUEST_UMP_IDX + 1))
      fi

      if [[ "$POST_AWAIT_IDX" -lt 0 ]]; then
        fail "requestUmp() is called but is not awaited (missing awaitAll(...)/.await()) before initAds()"
      else
        CANDIDATES=""
        for ((i = POST_AWAIT_IDX; i < ${#UI_LINES[@]}; i++)); do
          names=$(echo "${UI_LINES[$i]}" | grep -oE '\b[A-Za-z_][A-Za-z0-9_]*\(\)' | sed -E 's/\(\)$//' || true)
          CANDIDATES="${CANDIDATES}
${names}"
        done
        CANDIDATES=$(echo "$CANDIDATES" | sed '/^$/d' | sort -u)

        FOUND=0
        for fn in $CANDIDATES; do
          if resolve_calls_init_ads "$fn" 6; then
            FOUND=1
            break
          fi
        done

        if [[ "$FOUND" -eq 1 ]]; then
          pass "requestUmp() is awaited before initAds() runs"
        else
          fail "initAds() is not reachable from the calls made in ${SPLASH_ENTRY_FUNCTION}() after requestUmp() completes"
        fi
      fi
    fi
  fi
fi

section "5. MyApplication — TaichiConfig enabled"

if [[ ! -f "$MY_APPLICATION_FILE" ]]; then
  skip "MyApplication file not found: $MY_APPLICATION_FILE"
else
  if grep -Fq 'coreConfig.taichi = TaichiConfig(true)' "$MY_APPLICATION_FILE"; then
    pass "coreConfig.taichi = TaichiConfig(true) is configured"
  else
    fail "coreConfig.taichi = TaichiConfig(true) not found in $MY_APPLICATION_FILE"
  fi
fi

section "RESULT"

echo "  Passed : $PASS"
echo "  Failed : $FAIL"
echo "  Skipped: $SKIP"
echo

if [[ "$FAIL" -gt 0 ]]; then
  echo "❌ CI CHECKER FAILED"
  exit 1
fi

echo "✅ CI CHECKER PASSED"