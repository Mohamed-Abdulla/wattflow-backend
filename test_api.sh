#!/usr/bin/env bash

# Exit immediately if a command exits with a non-zero status
set -e

# Load environment variables from .env if present
if [ -f .env ]; then
    export $(grep -v '^#' .env | xargs)
fi

API_KEY="${KONG_CLIENT_API_KEY:-super-secret-api-key}"

echo "========================================================="
echo "🔋 Starting API Integration and gRPC Validation Test 🔋"
echo "========================================================="

# Helper to format output
print_header() {
    echo -e "\n🔹 \033[1;34m$1\033[0m"
}

# 1. Ensure Alice and Bob exist or create them
print_header "Step 1: Setting up mock users in user-service..."

# Create User Alice with dynamic email
echo "Registering User Alice..."
RANDOM_ALICE=$RANDOM
ALICE_RESPONSE=$(curl -s -X POST http://localhost:8000/api/v1/user \
  -H "Content-Type: application/json" \
  -d "{\"name\": \"Alice\", \"surname\": \"Smith\", \"email\": \"alice.test.${RANDOM_ALICE}@example.com\", \"address\": \"123 Energy St\", \"alerting\": true, \"energyAlertingThreshold\": 500.0}")

# Extract Alice's ID
ALICE_ID=$(echo "$ALICE_RESPONSE" | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2)
echo "Alice ID: $ALICE_ID"

# Create User Bob with dynamic email
echo "Registering User Bob..."
RANDOM_BOB=$RANDOM
BOB_RESPONSE=$(curl -s -X POST http://localhost:8000/api/v1/user \
  -H "Content-Type: application/json" \
  -d "{\"name\": \"Bob\", \"surname\": \"Jones\", \"email\": \"bob.test.${RANDOM_BOB}@example.com\", \"address\": \"456 Grid Ave\", \"alerting\": false, \"energyAlertingThreshold\": 1000.0}")

BOB_ID=$(echo "$BOB_RESPONSE" | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2)
echo "Bob ID: $BOB_ID"

# 2. Add smart devices for Alice and Bob
print_header "Step 2: Adding smart devices via device-service..."

echo "Adding 5 Smart Devices for Alice..."
curl -s -X POST http://localhost:8000/api/v1/device -H "Content-Type: application/json" -d "{\"name\": \"Nest Thermostat\", \"type\": \"THERMOSTAT\", \"location\": \"Hallway\", \"userId\": $ALICE_ID}" > /dev/null
curl -s -X POST http://localhost:8000/api/v1/device -H "Content-Type: application/json" -d "{\"name\": \"Google Nest Audio\", \"type\": \"SPEAKER\", \"location\": \"Living Room\", \"userId\": $ALICE_ID}" > /dev/null
curl -s -X POST http://localhost:8000/api/v1/device -H "Content-Type: application/json" -d "{\"name\": \"Kitchen Light\", \"type\": \"LIGHT\", \"location\": \"Kitchen\", \"userId\": $ALICE_ID}" > /dev/null
curl -s -X POST http://localhost:8000/api/v1/device -H "Content-Type: application/json" -d "{\"name\": \"Front Lock\", \"type\": \"LOCK\", \"location\": \"Front Door\", \"userId\": $ALICE_ID}" > /dev/null
curl -s -X POST http://localhost:8000/api/v1/device -H "Content-Type: application/json" -d "{\"name\": \"Nest Doorbell\", \"type\": \"DOORBELL\", \"location\": \"Front Door\", \"userId\": $ALICE_ID}" > /dev/null
echo "Alice's devices added."

echo "Adding 5 Smart Devices for Bob..."
curl -s -X POST http://localhost:8000/api/v1/device -H "Content-Type: application/json" -d "{\"name\": \"Ring Camera\", \"type\": \"CAMERA\", \"location\": \"Front Porch\", \"userId\": $BOB_ID}" > /dev/null
curl -s -X POST http://localhost:8000/api/v1/device -H "Content-Type: application/json" -d "{\"name\": \"Smart Lock\", \"type\": \"LOCK\", \"location\": \"Back Door\", \"userId\": $BOB_ID}" > /dev/null
curl -s -X POST http://localhost:8000/api/v1/device -H "Content-Type: application/json" -d "{\"name\": \"Bedroom Light\", \"type\": \"LIGHT\", \"location\": \"Master Bedroom\", \"userId\": $BOB_ID}" > /dev/null
curl -s -X POST http://localhost:8000/api/v1/device -H "Content-Type: application/json" -d "{\"name\": \"Living Room Speaker\", \"type\": \"SPEAKER\", \"location\": \"Living Room\", \"userId\": $BOB_ID}" > /dev/null
curl -s -X POST http://localhost:8000/api/v1/device -H "Content-Type: application/json" -d "{\"name\": \"Basement Thermostat\", \"type\": \"THERMOSTAT\", \"location\": \"Basement\", \"userId\": $BOB_ID}" > /dev/null
echo "Bob's devices added."

# 3. Query devices list to verify mapping
print_header "Step 3: Querying devices by User ID..."
echo "Querying Alice's devices:"
curl -s http://localhost:8000/api/v1/device/user/$ALICE_ID

echo -e "\n\nQuerying Bob's devices:"
curl -s http://localhost:8000/api/v1/device/user/$BOB_ID

# 4. Query all devices list
print_header "Step 4: Querying all devices in system..."
curl -s http://localhost:8000/api/v1/device

# 5. Verify gRPC check behaves as expected (Failure Case)
print_header "Step 5: Testing gRPC user validation with non-existent User ID 9999..."
curl -i -X POST http://localhost:8000/api/v1/device \
  -H "Content-Type: application/json" \
  -d '{"name": "Ghost Plug", "type": "THERMOSTAT", "location": "Basement", "userId": 9999}'

# 6. Test Ingestion Service REST Endpoint via Gateway with Key Authorization
print_header "Step 6: Testing Energy Usage Ingestion Endpoint with ApiKey..."
CURRENT_TIMESTAMP=$(date -u +"%Y-%m-%dT%H:%M:%SZ")
echo "Ingesting 1.45 kWh energy usage for device ID 4 at $CURRENT_TIMESTAMP..."
curl -i -X POST http://localhost:8000/api/v1/ingestion \
  -H "Content-Type: application/json" \
  -H "apikey: $API_KEY" \
  -d "{\"deviceId\": 4, \"energyConsumed\": 1.45, \"timestamp\": \"$CURRENT_TIMESTAMP\"}"

# 7. Test Usage Service history endpoint through Gateway
print_header "Step 7: Fetching Device 4 Usage History via Gateway (Authenticated)..."
curl -s "http://localhost:8000/api/v1/usage/device/4?range=1h" \
  -H "apikey: $API_KEY"

echo -e "\n\nStep 7b: Fetching Device 4 Usage History (Expecting 401 Unauthorized)..."
curl -i -s "http://localhost:8000/api/v1/usage/device/4?range=1h" | head -n 10

echo -e "\n========================================================="
echo "🎉 API Integration and gRPC Validation Test Complete 🎉"
echo "========================================================="

