# Mutational Tests Demo

This module preserves the demonstrated `ShoppingCartDemo` from the
`move-mutational` branch. It uses released `mutational-testing:9.0.0` and
`MutationListener`, registered once in `src/test/resources/testng.xml`.
The scenario extends `Mutational`; its four steps are plain public methods, with
a class-level `@Test`. The inherited `scenario` method drives execution.

The steps and their `PhasedTestManager.produce` / `consume` dependencies are:

| Step | Produces | Consumes |
| ---- | -------- | -------- |
| `loginToSite` | `authToken` | Nothing |
| `searchProduct` | `product`, `productPrice` | Nothing |
| `addProductToCart` | `cart` | `product` |
| `checkout` | Nothing | `authToken`, `cart`, `product`, `productPrice` |

Login is independent of browsing and adding a product. Checkout needs both login
and a filled cart, and checks that the paid price equals the browsed price.
State is shared through the framework, not scenario instance fields.

Use JDK 11+, Maven, and Bash. Run the following commands from this directory:

```bash
cd mutational-tests
```

## 1. Normal execution

```bash
mvn clean test
```

Expected: success. The scenario runs in its normal source order.
`TestRollOut` provisions and loads the database in standard and permutational
modes. Interruptive and non-interruptive modes load the existing database without
resetting it. Login also reloads the database, as in the demonstrated scenario.

## 2. Non-breaking system change

```bash
bash provisionSystem.sh
mvn clean test '-DMUTATIONAL.EXECUTION.MODE=INTERRUPTIVE(PRODUCER)'
bash updateSystem_normal.sh
mvn clean test '-DMUTATIONAL.EXECUTION.MODE=INTERRUPTIVE(CONSUMER)'
```

Expected: success. The producer saves context in `phased_output/`; the consumer
resumes after the interruption. The normal update writes unchanged prices.
The four-step scenario has four-step shuffle groups, such as
`phased-shuffledGroup_3_1`.

## 3. Breaking system change

```bash
bash provisionSystem.sh
mvn clean test '-DMUTATIONAL.EXECUTION.MODE=INTERRUPTIVE(PRODUCER)'
bash updateSystem_changePrice.sh
mvn clean test '-DMUTATIONAL.EXECUTION.MODE=INTERRUPTIVE(CONSUMER)'
```

Expected: the consumer fails with:

```text
We should have the same price as before expected [71] but found [56]
```

As in `move-mutational`, the breaking update changes the price for
`phased-shuffledGroup_3_1`. That group logs in, browses and adds the product before
the update, then checks out afterward.

## 4. Non-interruptive event: cache loss and recovery

Gremlins clears the in-memory price cache without changing the database on disk.
Target checkout, after the browsed price has been stored:

```bash
bash provisionSystem.sh
mvn clean test \
  '-DMUTATIONAL.EXECUTION.MODE=NON_INTERRUPTIVE(23)' \
  -DMUTATIONAL.EVENTS.NONINTERRUPTIVE=com.my.web.shop.Gremlins \
  '-DMUTATIONAL.EVENTS.TARGET=com.my.web.shop.ShoppingCartDemo#checkout'
```

Expected: failure with `expected [44] but found [-1]`.
Version 9.0.0 requires the executable enum spelling `NON_INTERRUPTIVE`, with an
underscore. Behavior `23` waits for event startup before checkout.
Gremlins implements `waitTillStarted()` with a latch so cache clearing completes
before checkout. An explicit event target uses the `phased-singleRun` product.

Enable the optional application-side recovery without editing the scenario:

```bash
mvn clean test \
  '-DMUTATIONAL.EXECUTION.MODE=NON_INTERRUPTIVE(23)' \
  -DMUTATIONAL.EVENTS.NONINTERRUPTIVE=com.my.web.shop.Gremlins \
  '-DMUTATIONAL.EVENTS.TARGET=com.my.web.shop.ShoppingCartDemo#checkout' \
  -Ddemo.reloadPrices=true
```

Expected: success. `ShoppingBasket.fetchPrice` reloads disk prices when its cache
is empty. Recovery remains off by default to preserve the failure demonstration.

## 5. Permutational execution

```bash
mvn clean test -DMUTATIONAL.EXECUTION.MODE=PERMUTATIONAL
```

Expected: **three passing scenario invocations**, one for each valid ordering:

| Group | Step order | Product price |
| ----- | ---------- | ------------- |
| `PERMUTATIONAL_lestatct_*` | login, search, add, checkout | 7 |
| `PERMUTATIONAL_statlect_*` | search, add, login, checkout | 13 |
| `PERMUTATIONAL_stleatct_*` | search, login, add, checkout | 11 |

These are the demonstrated branch's scenario and product fixtures. Search must
precede add; login and add must precede checkout. Login can move before search,
between search and add, or between add and checkout. The framework derives all
three orderings from the data dependencies, rather than a hard-coded test order.
The scenario prints each step, group and browsed price so the permutations are
visible in the output.

The final group suffix is its enumeration position, such as `3-3`; positions may
differ from those in the reference branch. Provisioning covers all three
positions for each ordering so every invocation uses a real configured price,
never a misleading `-1 == -1` checkout.

Provisioning is automatic for this mode. Use `PERMUTATIONAL`, not the misspelling
`PERMUATIONAL` found in parts of the upstream documentation.

Reports are in `target/surefire-reports/`. Preserve `phased_output/` between
producer and consumer runs; `mvn clean` preserves it. Do not run standard or
permutational mode between a producer and its consumer, since they reset prices.
Run `bash ../verifyDemos.sh` to verify both models, their intended failures and
cache recovery, and the exact three permutations with their prices.
