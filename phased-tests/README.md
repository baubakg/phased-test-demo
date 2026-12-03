# Legacy Phased Tests Demo

This demo uses `phased-testing-testng:9.0.0` and the annotation-driven authoring
model. `TestShoppingBasket` is annotated with `@PhasedTest` and `@Test`; TestNG
runs its three steps separately. `PhasedTestListener` is registered once in
`src/test/resources/testng.xml`.

The scenario browses a product, adds it to a basket, and pays for it.
`PhasedTestManager.produce` and `consume` preserve the browsed price and basket
product between steps and across a system update. Search produces the product ID,
add consumes it and produces the basket product, and checkout consumes that
product and the browsed price. These explicit data dependencies
preserve the search -> basket -> checkout order.

Use JDK 11+, Maven, and Bash. All commands below run from this directory:

```bash
cd phased-tests
```

## 1. Normal execution

```bash
mvn clean test
```

Expected: success. `TestRollOut.prepareSystem` provisions the price database in
`STANDARD` mode and loads it. It checks `ExecutionMode` directly rather than using
the old phase-only `@BeforePhase` setup. Interruptive and non-interruptive runs
load the existing database without resetting it. Code-based step ordering is enabled in the parent POM,
before the listener discovers the scenario.

## 2. Non-breaking system change

```bash
bash provisionSystem.sh
mvn clean test '-DMUTATIONAL.EXECUTION.MODE=INTERRUPTIVE(PRODUCER)'
bash updateSystem_normal.sh
mvn clean test '-DMUTATIONAL.EXECUTION.MODE=INTERRUPTIVE(CONSUMER)'
```

Expected: success. The framework shuffles the interruption across the three-step
scenario. The producer saves context in `phased_output/`; the consumer resumes
the remaining steps. The normal update writes the same prices.

## 3. Breaking system change

Start a fresh producer run:

```bash
bash provisionSystem.sh
mvn clean test '-DMUTATIONAL.EXECUTION.MODE=INTERRUPTIVE(PRODUCER)'
bash updateSystem_changePrice.sh
mvn clean test '-DMUTATIONAL.EXECUTION.MODE=INTERRUPTIVE(CONSUMER)'
```

Expected: the consumer fails with:

```text
We should have the same price as before expected [52] but found [56]
```

The update changes the price for `phased-shuffledGroup_2_1`: this group browsed and
added the product before the update but pays afterward.

## 4. Non-interruptive event: cache loss and recovery

Gremlins clears the in-memory price cache, not the database on disk.
Target checkout so the browsed price is already stored before the cache is lost:

```bash
bash provisionSystem.sh
mvn clean test \
  '-DMUTATIONAL.EXECUTION.MODE=NON_INTERRUPTIVE(23)' \
  -DMUTATIONAL.EVENTS.NONINTERRUPTIVE=com.my.web.shop.Gremlins \
  '-DMUTATIONAL.EVENTS.TARGET=com.my.web.shop.TestShoppingBasket#payForProduct'
```

Expected: failure with `Our price should not be the default price`.
Version 9.0.0's executable mode name uses the underscore spelling
`NON_INTERRUPTIVE`, even though the upstream guide calls it "NON-INTERRUPTIVE".
Behavior `23` waits for event startup before the step body runs. Gremlins uses
`waitTillStarted()` and a latch to ensure the cache has actually been cleared.
An explicit event target selects the `phased-singleRun` product.

Enable the recovery implementation without editing source:

```bash
mvn clean test \
  '-DMUTATIONAL.EXECUTION.MODE=NON_INTERRUPTIVE(23)' \
  -DMUTATIONAL.EVENTS.NONINTERRUPTIVE=com.my.web.shop.Gremlins \
  '-DMUTATIONAL.EVENTS.TARGET=com.my.web.shop.TestShoppingBasket#payForProduct' \
  -Ddemo.reloadPrices=true
```

Expected: success. `ShoppingBasket.fetchPrice` reloads the database when its cache
is empty. Recovery is deliberately off by default to keep the failure demo.

Reports are in `target/surefire-reports/`. Keep `phased_output/` between producer
and consumer runs; `mvn clean` preserves it. To verify all demonstrations for both
authoring models automatically, run `bash ../verifyDemos.sh`.
