#
# MIT License
#
# © Copyright 2022 Adobe. All rights reserved.
#
# Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
#
# The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
#
# THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
#

set -euo pipefail
cd "$(dirname "$0")"
root=$PWD
log=$(mktemp)
trap 'rm -f "$log"' EXIT

run() {
    if "$@" > "$log" 2>&1; then
        return 0
    else
        cat "$log"
        return 1
    fi
}

run_test() {
    run mvn -B -ntp clean test "$@"
    if ! grep -Eq 'Tests run: [1-9][0-9]*, Failures: 0, Errors: 0, Skipped: 0' "$log"; then
        echo "Expected non-skipped, passing tests" >&2
        cat "$log"
        return 1
    fi
}

expect_failure() {
    local expected=$1
    shift
    if "$@" > "$log" 2>&1; then
        echo "Expected a demo assertion failure, but the command succeeded: $*" >&2
        cat "$log"
        return 1
    fi
    if ! grep -Fq "$expected" "$log" ||
            ! grep -Eq 'Tests run: [1-9][0-9]*, Failures: 1, Errors: 0, Skipped: 0' "$log"; then
        echo "Expected exactly one assertion failure, no errors or skips: $expected" >&2
        cat "$log"
        return 1
    fi
}

for module in phased-tests mutational-tests; do
    cd "$root/$module"
    price_failure='expected [52] but found [56]'
    cache_failure='Our price should not be the default price'
    event_target='com.my.web.shop.TestShoppingBasket#payForProduct'
    if [ "$module" = mutational-tests ]; then
        price_failure='expected [71] but found [56]'
        cache_failure='expected [44] but found [-1]'
        event_target='com.my.web.shop.ShoppingCartDemo#checkout'
    fi
    run_test
    echo "$module: standard execution passed"

    run bash provisionSystem.sh
    run_test '-DMUTATIONAL.EXECUTION.MODE=INTERRUPTIVE(PRODUCER)'
    run bash updateSystem_normal.sh
    run_test '-DMUTATIONAL.EXECUTION.MODE=INTERRUPTIVE(CONSUMER)'
    echo "$module: non-breaking upgrade passed"

    run bash provisionSystem.sh
    run_test '-DMUTATIONAL.EXECUTION.MODE=INTERRUPTIVE(PRODUCER)'
    run bash updateSystem_changePrice.sh
    expect_failure "$price_failure" \
        mvn -B -ntp clean test '-DMUTATIONAL.EXECUTION.MODE=INTERRUPTIVE(CONSUMER)'
    echo "$module: breaking upgrade detected"

    run bash provisionSystem.sh
    nie=('-DMUTATIONAL.EXECUTION.MODE=NON_INTERRUPTIVE(23)'
         '-DMUTATIONAL.EVENTS.NONINTERRUPTIVE=com.my.web.shop.Gremlins'
         "-DMUTATIONAL.EVENTS.TARGET=$event_target")
    expect_failure "$cache_failure" \
        mvn -B -ntp clean test "${nie[@]}"
    echo "$module: cache loss detected"
    run_test "${nie[@]}" -Ddemo.reloadPrices=true
    echo "$module: cache recovery passed"
done

assert_permutation() {
    local expected_prefix=$1 expected_order=$2 expected_price=$3
    local event group details actual_order= actual_price=
    while read -r event group details; do
        if [[ "$group" == "$expected_prefix"* ]]; then
            case "$event" in
                ShoppingCartDemo.*) actual_order="${actual_order}${event#ShoppingCartDemo.}," ;;
            esac
            if [ "$event" = ShoppingCartDemo.searchProduct ]; then
                actual_price=$details
            fi
        fi
    done < "$log"
    if [ "$actual_order" != "$expected_order" ] ||
            [ "$actual_price" != "price is $expected_price" ]; then
        echo "Unexpected order or product price for $expected_prefix: $actual_order ($actual_price)" >&2
        cat "$log"
        return 1
    fi
}

cd "$root/mutational-tests"
run_test -DMUTATIONAL.EXECUTION.MODE=PERMUTATIONAL
if ! grep -Fq 'Tests run: 3, Failures: 0, Errors: 0, Skipped: 0' "$log"; then
    echo "Expected exactly three passing permutations" >&2
    cat "$log"
    exit 1
fi
assert_permutation PERMUTATIONAL_lestatct_ \
    'loginToSite,searchProduct,addProductToCart,checkout,' 7
assert_permutation PERMUTATIONAL_statlect_ \
    'searchProduct,addProductToCart,loginToSite,checkout,' 13
assert_permutation PERMUTATIONAL_stleatct_ \
    'searchProduct,loginToSite,addProductToCart,checkout,' 11
echo "mutational-tests: all three valid permutations and their prices verified"
