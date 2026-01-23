# Coupon Code Service

A promo code management service for an e-commerce platform. This service allows marketing teams to create promotional codes in bulk and customers to redeem them for discounts.

## Instructions

### Goal
Complete the implementation of the coupon redemption flow and get all tests passing.

### Time Expectation
This assessment is designed to take **2-3 hours**. We respect your time - don't feel pressured to spend significantly more than this.

### Evaluation Criteria
- **Implementation Quality:** Clean, readable code that handles edge cases
- **Testing:** Getting the provided tests to pass
- **Code Review:** Identifying and discussing any issues in existing code
- **Communication:** Clearly articulating your approach and reasoning

### Getting Started
1. Clone this repository
2. Create a **new public repository** on GitHub or GitLab under your account
3. Update the remote to point to your new repo:
```bash
git remote set-url origin <your-repo-url>
git push -u origin main
```

### Submission
When complete, ensure all your changes are committed and pushed to your repository. Email the link to your public repo to your recruiting contact.

We'll review your commit history, so commit early and often as you work through the solution.

---

## Your Mission

You're joining a team that maintains this coupon service. The create flow is working, but the **redemption logic is not implemented**. Your task is to complete the implementation and get the tests passing.

## Architecture

This service follows **hexagonal architecture** (ports and adapters):

```
┌─────────────────────────────────────────────────────────────────────────┐
│                              API LAYER                                  │
│  POST /api/codes              POST /api/codes/{code}/redeem             │
└─────────────────────────────────────────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                            CORE DOMAIN                                  │
│                                                                         │
│   Command ──▶ Handler ──▶ State Store (Redis) ──▶ Event (Kafka)         │
│                               │                                         │
│                               ▼                                         │
│                     ┌─────────────────┐                                 │
│                     │  Fraud Service  │                                 │
│                     │   (external)    │                                 │
│                     └─────────────────┘                                 │
└─────────────────────────────────────────────────────────────────────────┘
                                    │
                                    ▼
                          ┌─────────────────┐
                          │  Kafka Topics   │
                          │ coupon.events   │
                          └─────────────────┘
```

### Key Components

| Component | Purpose |
|-----------|---------|
| **Redis (State Store)** | Source of truth for coupon state |
| **Kafka** | Event publishing for downstream consumers |
| **Fraud Service** | External service to detect fraudulent redemptions |

## What's Implemented

| Component | Status |
|-----------|--------|
| Domain entities (`Coupon`, `CouponCode`, events) | ✅ Complete |
| REST controllers and DTOs | ✅ Complete |
| Create codes handler | ✅ Complete |
| Redis state store adapter | ✅ Complete |
| Kafka event publisher | ✅ Complete |
| Fraud detection adapter | ✅ Complete |
| Docker Compose (Redis, Kafka) | ✅ Complete |

## What You Need to Implement

### Redemption Handler (`RedeemCodeHandler.java`)

The core business logic for redeeming a code. Currently throws `UnsupportedOperationException`.

**Location:** `core/command/handler/RedeemCodeHandler.java`

Examine the available dependencies and `RedemptionResult` to understand what outcomes are possible. The unit tests in `RedeemCodeHandlerTest.java` describe the expected behavior.

## Running the Application

### Prerequisites
- Java 21
- Docker & Docker Compose

### Start Infrastructure
```bash
docker-compose up -d
```

This starts:
- Redis on port 6379
- Kafka on port 9092

### Run Application
```bash
./gradlew bootRun
```

### Run Tests
```bash
# Make sure Docker is running first
docker-compose up -d

./gradlew test
```

### Test the API
Open `requests.http` in IntelliJ and click the green play button next to any request.
