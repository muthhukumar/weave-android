# usage: WEAVE_LOGS=<folder> pc-resume.sh <ID> <worktree> <prompt file in WEAVE_LOGS> <session id> <model#max>   Next round in the same session.
# The part that continues after an overload has never run for real.
ID="$1"; W="$2"; P="$3"; sid="$4"; S="${WEAVE_LOGS:?set WEAVE_LOGS to a folder for prompts and logs}"; J="$S/$ID.jsonl"; N="$S/$ID.notes"; E="$S/$ID.err"; export MSYS_NO_PATHCONV=1
cd "$W" || exit 1
log(){ echo "$(date +%H:%M:%S) $*" | tee -a "$N"; }
active(){ opencode api GET /api/session/active | jq -r --arg s "$1" '.data | has($s)'; }
M="${5:?model missing}"; case "$M" in opencode-go/muse-ember-1.1-free#max|opencode-go/subq-savant-1.4-free#max) ;; *) echo "model not allowed: $M"; exit 9;; esac
[ -e "$J" ] && [ -n "$sid" ] || { log "nothing to continue, not starting"; exit 6; }
n=$(opencode api GET /api/session/active | jq -r '.data | length'); [ "$n" = 0 ] || { log "active sessions: ${n:-unreadable}, not starting"; exit 7; }
log "start again, same session"; msg="$(cat "$S/$P")"
for try in $(seq 1 15); do
  from=$(wc -l < "$J" 2>/dev/null || echo 0)
  if [ -z "$sid" ]; then opencode run -m "$M" --title "$ID worker" --format json --thinking "$msg" </dev/null >> "$J" 2>> "$E"
  else opencode run -m "$M" --session "$sid" --format json --thinking "$msg" </dev/null >> "$J" 2>> "$E"; fi
  c=$?; sid=$(head -1 "$J" | jq -r '.sessionID // empty'); log "client ended, exit $c, session $sid"
  [ -n "$sid" ] || { log "no session was created, stopping"; tail -5 "$E"; exit 8; }
  while a=$(active "$sid"); [ "$a" = true ]; do sleep 30; done
  [ "$a" = false ] || { log "cannot read the active sessions, stopping"; exit 3; }
  out=$(opencode api GET "/api/session/$sid" | jq -r .data.outcome); log "idle, outcome $out"
  [ "$out" = succeeded ] && exit 0
  if { tail -n +$((from+1)) "$J" | jq -r 'select(.type=="error")'; tail -5 "$E"; } | grep -qiE 'overloaded|rate-limit|429'; then
    log "overloaded, pausing 180 s"; sleep 180
    [ "$(active "$sid")" = false ] || { log "session became active by itself, not starting a second loop"; exit 4; }
    log "continuing"; msg="Go on where you stopped, same brief and rules."
  else log "ended for another reason"; exit 2; fi
done
log "gave up after 15 tries"; exit 5
