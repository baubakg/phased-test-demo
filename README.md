# Phased and Mutational Test Demos

Two runnable shopping-basket demos for [phased-testing 9.0.0](https://github.com/adobe/phased-testing/tree/phased-testing-parent-9.0.0).
Both browse a product, add it to a basket, and check that the checkout price matches
the browsed price, including when a system change interrupts the scenario.
This is a teaching example, not a real web shop.
The mutational module preserves the four-step `ShoppingCartDemo` from
`move-mutational`, including login and its three dependency-valid permutations.

| Module | Authoring model | Framework artifact |
| ------ | --------------- | ------------------ |
| [phased-tests](phased-tests/README.md) | Legacy `@PhasedTest` and TestNG step methods | `phased-testing-testng:9.0.0` |
| [mutational-tests](mutational-tests/README.md) | `extends Mutational` and plain step methods | `mutational-testing:9.0.0` |

Each module contains its own small demo application, TestNG suite, provisioning
scripts, and instructions. Neither demo depends on the other. The parent POM
shares dependency versions and build configuration.

## Requirements and quick start

Use JDK 11 or newer, Maven, and Bash. From the repository root:

```bash
mvn clean test
```

This runs both demos in standard mode; provisioning is automatic.
To run just one, use `mvn -pl phased-tests clean test` or
`mvn -pl mutational-tests clean test`.

For the complete demonstrations, including checks that deliberately broken
upgrades and cache loss are detected, run:

```bash
bash verifyDemos.sh
```

The script succeeds only when the happy paths and cache recovery succeed and the
negative cases fail with the expected assertions. It also checks the exact three
mutational permutations, their step orders, and their configured product prices.
See each module's README for the individual commands and explanations.

To run the permutation example directly:

```bash
mvn -pl mutational-tests clean test -DMUTATIONAL.EXECUTION.MODE=PERMUTATIONAL
```

## Execution and state

Both demos use `MUTATIONAL.EXECUTION.MODE` instead of the deprecated
`PHASED.TESTS.PHASE`, and `MUTATIONAL.EVENTS.*` for non-interruptive events.
Quote arguments containing parentheses in your shell.

Run manual multi-stage demos **from the chosen module directory**. Each module
keeps its own `products.properties` and `phased_output/` data. Maven `clean` removes
`target/` but preserves the producer's state so the consumer can resume it.
Do not delete `phased_output/`, switch modules, or run standard or permutational
mode between a producer and its consumer.

On Java 9+, the build opens `java.lang` to the framework so expected assertion
failures can be reported correctly on modular JDKs, including Java 21.