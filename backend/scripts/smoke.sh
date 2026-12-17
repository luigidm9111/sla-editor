#!/usr/bin/env bash
# Smoke test end-to-end con curl. Uso: scripts/smoke.sh [BASE_URL]   (default http://127.0.0.1:8080)
set -u
B="${1:-http://127.0.0.1:8080}"; A="$B/SLAEDITOR/rest"; FAIL=0
U="Smoke$RANDOM"
t() { # t <descrizione> <atteso-substring> <comando...>
  local d="$1" e="$2"; shift 2; local out; out=$("$@" 2>&1)
  if [[ "$out" == *"$e"* ]]; then echo "PASS  $d  -> ${out:0:110}"; else echo "FAIL  $d (atteso '$e') -> ${out:0:200}"; FAIL=1; fi
}
c() { curl -s -m 20 -w ' [HTTP %{http_code}]' "$@"; }
t "health" '"status":"UP"' c "$A/health"
ID=$(curl -s -X POST "$A/user/$U/Test"); echo "user id=$ID"
t "POST user (ripetuto = stesso id)" "$ID" c -X POST "$A/user/$U/Test"
t "GET user" "$ID" c "$A/user/$U/Test"
t "GET user inesistente" "404" c "$A/user/Nobody/Nobody"
t "categories" '"custom web app","external software as service","storage as service"' c "$A/categories"
C1=$(curl -s -D- -o/dev/null -X POST "$A/components/Web%20front/Sito%20web/$ID/custom%20web%20app" | tr -d '\r' | awk -F': ' 'tolower($1)=="x-component-id"{print $2}')
echo "component1=$C1"
t "POST component duplicato" "409" c -X POST "$A/components/Web%20front/x/$ID/custom%20web%20app"
t "POST component tipo errato" "400" c -X POST "$A/components/Zzz/x/$ID/nope"
t "POST component desc vuota (//)" "HTTP" c -X POST "$A/components/NoDesc//$ID/storage%20as%20service"
t "POST /components JSON" '"type":"storage as service"' c -X POST -H 'Content-Type: application/json' -d "{\"name\":\"DB store\",\"description\":\"con / slash\",\"iduser\":$ID,\"type\":\"storage as service\"}" "$A/components"
t "GET components" '"name":"Web front"' c "$A/components/$ID"
t "threats (28)" '"idThreat":28' c "$A/threats"
curl -s "$A/threats" | python3 -c 'import sys,json;d=json.load(sys.stdin);print("   n_threats=",len(d))'
t "threats/custom web app" 'Injection' c "$A/threats/custom%20web%20app"
t "threats/categoria ignota" "404" c "$A/threats/foo"
t "assoc comp-threat" "200" c -X POST "$A/assoc/$C1/1"
t "assoc threat (Injection=8)" "200" c -X POST "$A/assoc/$C1/8"
t "assoc threat non valido per tipo (Modifying Metadata)" "400" c -X POST "$A/assoc/$C1/22"
t "risk calc fig.5" '"likelihood":4.375' c -X POST -H 'Content-Type: application/json' -d '{"skillLevel":5,"motive":2,"opportunity":7,"size":1,"easeOfDiscovery":3,"easeOfExploit":6,"awareness":9,"intrusionDetection":2,"lossOfConfidentiality":9,"lossOfIntegrity":7,"lossOfAvailability":5,"lossOfAccountability":8,"financialDamage":1,"reputationDamage":2,"nonCompliance":1,"privacyViolation":5}' "$A/risk/calc"
t "risk calc fattore 10" "400" c -X POST -H 'Content-Type: application/json' -d '{"motive":10}' "$A/risk/calc"
t "risk save STRIDE" '"overall":"CRITICAL"' c -X PUT -H 'Content-Type: application/json' -d '{"mode":"STRIDE","items":[{"key":"SPOOFING","factors":{"skillLevel":8,"motive":9,"opportunity":9,"size":9,"easeOfDiscovery":9,"easeOfExploit":9,"awareness":9,"intrusionDetection":9,"lossOfConfidentiality":9,"lossOfIntegrity":9,"lossOfAvailability":9,"lossOfAccountability":9}},{"key":"TAMPERING","factors":{"skillLevel":1,"motive":1}}]}' "$A/risk/$C1"
t "GET risk" '"threats":[' c "$A/risk/$C1"
t "controllisuggeriti?component" '"required":' c "$A/controllisuggeriti?component=$C1"
curl -s "$A/controllisuggeriti" | python3 -c 'import sys,json;d=json.load(sys.stdin);print("   n_suggeriti=",len(d),"keys=",sorted(d[0].keys())[:8])'
curl -s "$A/controls" | python3 -c 'import sys,json,collections;d=json.load(sys.stdin);print("   n_controls=",len(d),dict(collections.Counter(x["stride"] for x in d)))'
t "assocControl RA-5 / SC-23(1)" "200" bash -c "curl -s -o/dev/null -w '[HTTP %{http_code}]' -X POST '$A/assocControl/SC-23(1)/$C1'; curl -s -o/dev/null -w '[HTTP %{http_code}]' -X POST '$A/assocControl/RA-5/$C1'; curl -s -o/dev/null -w '[HTTP %{http_code}]' -X POST '$A/assocControl/AC-2/$C1'"
t "assocControl inesistente" "404" c -X POST "$A/assocControl/ZZ-99/$C1"
t "metrics/{id}" '"metricname"' c "$A/metrics/$C1"
t "metricsthreat/{id}" 'Injection' c "$A/metricsthreat/$C1"
t "PUT selectedmetrics" '"selected":true' c -X PUT -H 'Content-Type: application/json' -d '[{"metricId":1,"value":"95"},{"metricId":36,"value":"yes"}]' "$A/selectedmetrics/$C1"
t "PUT selectedmetrics metrica non valida" "400" c -X PUT -H 'Content-Type: application/json' -d '[{"metricId":99999,"value":"1"}]' "$A/selectedmetrics/$C1"
curl -s "$A/sla/$C1" > /tmp/sla_$U.xml; head -c 1500 /tmp/sla_$U.xml; echo; python3 -c "import xml.dom.minidom,sys;xml.dom.minidom.parse('/tmp/sla_$U.xml');print('XML well-formed OK, bytes=',len(open('/tmp/sla_$U.xml').read()))"
t "sla download header" 'attachment; filename="Web_front.xml"' bash -c "curl -s -D- -o/dev/null '$A/sla/$C1?download=true' | grep -i content-disposition"
# upload schema (PNG 1x1)
printf '\x89PNG\r\n\x1a\n\x00\x00\x00\rIHDR\x00\x00\x00\x01\x00\x00\x00\x01\x08\x06\x00\x00\x00\x1f\x15\xc4\x89\x00\x00\x00\rIDATx\x9cc\xf8\xff\xff?\x00\x05\xfe\x02\xfe\xa7\x9a\xa0\xa0\x00\x00\x00\x00IEND\xaeB`\x82' > /tmp/s_$U.png
t "upload PNG" "200" c -X POST -H 'Content-Type: image/png' --data-binary @/tmp/s_$U.png "$A/upload/$ID"
t "upload non immagine" "415" c -X POST -H 'Content-Type: image/png' --data-binary 'hello' "$A/upload/$ID"
t "GET upload" "image/png" bash -c "curl -s -D- -o/dev/null '$A/upload/$ID' | grep -i content-type"
t "delassoc" "200" c -X POST "$A/delassoc/$C1"
t "delassocControl" "200" c -X POST "$A/delassocControl/$C1"
t "delete component" "200" c -X POST "$A/delete/$C1"
t "delete component inesistente" "404" c -X POST "$A/delete/$C1"
# auth
P="Passw0rd-$RANDOM"
R=$(curl -s -X POST -H 'Content-Type: application/json' -d "{\"name\":\"Auth$U\",\"surname\":\"X\",\"password\":\"$P\"}" "$A/auth/register"); echo "register -> $(echo "$R" | sed 's/"token":"[^"]*"/"token":"<...>"/')"
TOK=$(echo "$R" | python3 -c 'import sys,json;print(json.load(sys.stdin)["token"])'); AID=$(echo "$R" | python3 -c 'import sys,json;print(json.load(sys.stdin)["id"])')
t "password debole" "400" c -X POST -H 'Content-Type: application/json' -d '{"name":"W","surname":"W","password":"abc"}' "$A/auth/register"
t "login ok" '"token"' c -X POST -H 'Content-Type: application/json' -d "{\"name\":\"Auth$U\",\"surname\":\"X\",\"password\":\"$P\"}" "$A/auth/login"
t "login errato" "401" c -X POST -H 'Content-Type: application/json' -d "{\"name\":\"Auth$U\",\"surname\":\"X\",\"password\":\"wrongwrong\"}" "$A/auth/login"
t "legacy GET su account protetto" "403" c "$A/user/Auth$U/X"
t "componenti account protetto senza token" "401" c "$A/components/$AID"
t "componenti con token" "[HTTP 200]" c -H "Authorization: Bearer $TOK" "$A/components/$AID"
t "componenti di altro utente con token" "403" c -H "Authorization: Bearer $TOK" "$A/components/$ID"
t "token invalido" "401" c -H "Authorization: Bearer abc" "$A/components/$AID"
t "auth/me" "Auth$U" c -H "Authorization: Bearer $TOK" "$A/auth/me"
t "logout" "204" c -X POST -H "Authorization: Bearer $TOK" "$A/auth/logout"
t "token dopo logout" "401" c -H "Authorization: Bearer $TOK" "$A/auth/me"
# static + SPA
t "static /" "<html" c "$B/"
t "static js" "angular" bash -c "curl -s '$B/js/app.js' | head -c 400"
t "SPA fallback /wizard/threats" "<html" c "$B/wizard/threats"
t "API sconosciuta = 404 JSON" '"status":404' c "$A/nonexistent"
t "WEB-INF non esposto" "404" c "$B/WEB-INF/web.xml"
[[ $FAIL == 0 ]] && echo "== SMOKE OK ==" || echo "== SMOKE: ci sono FAIL =="
exit $FAIL
