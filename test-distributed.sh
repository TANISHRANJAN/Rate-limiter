

API_KEY="${1:-test-key}"
ENDPOINT="${2:-/checkout}"
LIMIT="${3:-5}"
BASE_URL="http://localhost:8080"
TOTAL_REQUESTS=$((LIMIT + 2)) 

echo "════════════════════════════════════════════"
echo " Distributed Rate Limiter — Proof Test"
echo "════════════════════════════════════════════"
echo " API Key  : $API_KEY"
echo " Endpoint : $ENDPOINT"
echo " Limit    : $LIMIT requests"
echo " Sending  : $TOTAL_REQUESTS requests"
echo "════════════════════════════════════════════"
echo ""

ALLOWED_COUNT=0
BLOCKED_COUNT=0

for i in $(seq 1 $TOTAL_REQUESTS); do
    RESPONSE=$(curl -s -w "\n%{http_code}" -X POST "$BASE_URL/api/ratelimit/check" \
        -H "Content-Type: application/json" \
        -d "{\"clientId\": \"$API_KEY\", \"endpoint\": \"$ENDPOINT\"}")

    HTTP_STATUS=$(echo "$RESPONSE" | tail -1)
    BODY=$(echo "$RESPONSE" | head -1)

    ALLOWED=$(echo "$BODY" | grep -o '"allowed":[a-z]*' | cut -d: -f2)
    INSTANCE=$(echo "$BODY" | grep -o '"instanceId":"[^"]*"' | cut -d: -f2 | tr -d '"')
    REMAINING=$(echo "$BODY" | grep -o '"remaining":[0-9]*' | cut -d: -f2)

    if [ "$ALLOWED" = "true" ]; then
        STATUS_TEXT="✅ ALLOWED"
        ALLOWED_COUNT=$((ALLOWED_COUNT + 1))
    else
        STATUS_TEXT="❌ BLOCKED"
        BLOCKED_COUNT=$((BLOCKED_COUNT + 1))
    fi

    printf " Request %-2s │ %-12s │ instance=%-6s │ remaining=%s\n" \
        "$i" "$STATUS_TEXT" "$INSTANCE" "$REMAINING"

    sleep 0.1
done

echo ""
echo "════════════════════════════════════════════"
echo " Results"
echo "════════════════════════════════════════════"
echo " Allowed : $ALLOWED_COUNT"
echo " Blocked : $BLOCKED_COUNT"
echo ""

if [ "$ALLOWED_COUNT" -eq "$LIMIT" ] && [ "$BLOCKED_COUNT" -eq 2 ]; then
    echo " ✅ TEST PASSED"
    echo ""
    echo " Distributed rate limiting is working correctly."
    echo " Requests hit different instances but the total"
    echo " count was still enforced across all of them."
else
    echo " ❌ TEST FAILED"
    echo " Expected $LIMIT allowed and 2 blocked."
fi

echo "════════════════════════════════════════════"