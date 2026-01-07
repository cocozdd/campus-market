#!/bin/bash

# Day 1-2 Cache Metrics Testing Script
# This script tests the cache metrics functionality

set -e

echo "====================================="
echo "Day 1-2 Cache Metrics Test Script"
echo "====================================="
echo ""

# Color codes
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color

# Check if backend is running
echo -e "${YELLOW}Step 1: Checking if backend is running...${NC}"
if curl -s http://localhost:8080/actuator/health > /dev/null 2>&1; then
    echo -e "${GREEN}✓ Backend is running${NC}"
else
    echo -e "${RED}✗ Backend is not running. Please start it with: ./mvnw spring-boot:run${NC}"
    exit 1
fi
echo ""

# Test 1: Get initial cache metrics (cold start)
echo -e "${YELLOW}Step 2: Getting initial cache metrics (cold start)...${NC}"
INITIAL_METRICS=$(curl -s http://localhost:8080/api/metrics/cache)
echo "$INITIAL_METRICS" | jq '.'
echo ""

# Test 2: Trigger cache misses
echo -e "${YELLOW}Step 3: Triggering cache operations (10 goods list requests)...${NC}"
for i in {1..10}; do
    curl -s http://localhost:8080/api/goods > /dev/null
    echo -n "."
done
echo -e "\n${GREEN}✓ Completed 10 goods list requests${NC}"
echo ""

# Test 3: Query goods details (IDs 1-3)
echo -e "${YELLOW}Step 4: Querying goods details (IDs 1-3)...${NC}"
for id in {1..3}; do
    curl -s http://localhost:8080/api/goods/$id > /dev/null 2>&1 || echo -n ""
    echo -n "."
done
echo -e "\n${GREEN}✓ Completed goods detail requests${NC}"
echo ""

# Test 4: Query hot goods
echo -e "${YELLOW}Step 5: Querying hot goods...${NC}"
curl -s http://localhost:8080/api/goods/hot > /dev/null 2>&1 || echo ""
echo -e "${GREEN}✓ Completed hot goods request${NC}"
echo ""

# Test 5: Repeat requests to increase hit rate
echo -e "${YELLOW}Step 6: Repeating requests to increase cache hit rate...${NC}"
echo "- Goods list (20 requests)..."
for i in {1..20}; do
    curl -s http://localhost:8080/api/goods > /dev/null
done

echo "- Goods details (3 IDs × 5 times each)..."
for id in {1..3}; do
    for j in {1..5}; do
        curl -s http://localhost:8080/api/goods/$id > /dev/null 2>&1 || echo -n ""
    done
done

echo "- Hot goods (10 requests)..."
for i in {1..10}; do
    curl -s http://localhost:8080/api/goods/hot > /dev/null 2>&1 || echo -n ""
done
echo -e "${GREEN}✓ Completed repeated requests${NC}"
echo ""

# Test 6: Get final cache metrics
echo -e "${YELLOW}Step 7: Getting final cache metrics with hit rates...${NC}"
FINAL_METRICS=$(curl -s http://localhost:8080/api/metrics/cache)
echo "$FINAL_METRICS" | jq '.caches'
echo ""

# Test 7: Check Prometheus metrics
echo -e "${YELLOW}Step 8: Checking Prometheus metrics export...${NC}"
PROMETHEUS_METRICS=$(curl -s http://localhost:8080/actuator/prometheus | grep "cache_hits_total\|cache_misses_total" | head -20)
echo "$PROMETHEUS_METRICS"
echo ""

# Summary
echo "====================================="
echo -e "${GREEN}Testing Complete!${NC}"
echo "====================================="
echo ""
echo "Review the cache hit rates above:"
echo "- goods_detail target: >70%"
echo "- goods_list target: >60%"
echo "- hot_goods target: >80%"
echo ""
echo "Full test report saved in TEST_DAY1-2.md"
echo ""
