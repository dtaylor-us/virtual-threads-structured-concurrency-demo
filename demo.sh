#!/bin/bash

echo ""
echo "=============================="
echo " MISO Grid Dashboard Demo"
echo " JDK 25 + Spring Boot 3.4.5"
echo "=============================="
echo ""

echo "--- 1. SEQUENTIAL ---"
RESULT=$(curl -s http://localhost:8080/dashboard/sequential)
echo "$RESULT" | jq '{strategy: .strategy, responseTimeMs: .responseTimeMs}'
echo ""

echo "--- 2. VIRTUAL THREADS ---"
RESULT=$(curl -s http://localhost:8080/dashboard/virtual-threads)
echo "$RESULT" | jq '{strategy: .strategy, responseTimeMs: .responseTimeMs}'
echo ""

echo "--- 3. STRUCTURED CONCURRENCY ---"
RESULT=$(curl -s http://localhost:8080/dashboard/structured)
echo "$RESULT" | jq '{strategy: .strategy, responseTimeMs: .responseTimeMs}'
echo ""

echo "--- 4. FAILURE: STRUCTURED (fast fail) ---"
curl -s http://localhost:8080/dashboard/failure-demo/structured
echo ""

echo "--- 5. FAILURE: SEQUENTIAL (wasted work) ---"
curl -s http://localhost:8080/dashboard/failure-demo/sequential
echo ""
