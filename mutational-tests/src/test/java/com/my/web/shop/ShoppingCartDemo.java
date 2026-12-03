/*
 * MIT License
 *
 * © Copyright 2022 Adobe. All rights reserved.
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */
package com.my.web.shop;

import com.adobe.campaign.tests.integro.phased.Mutational;
import com.adobe.campaign.tests.integro.phased.PhasedTestManager;
import org.testng.Assert;
import org.testng.annotations.Test;

@Test
public class ShoppingCartDemo extends Mutational {

    public void loginToSite(String val) {
        ShoppingBasket.loadPriceDB();
        PhasedTestManager.produce("authToken","123456");
        System.out.println("ShoppingCartDemo.loginToSite "+val);
    }

    public void searchProduct(String val) {
        Product myProduct = ShoppingBasket.searchForProduct(val);

        PhasedTestManager.produce("product",val);
        PhasedTestManager.produce("productPrice",Integer.toString(myProduct.price));
        System.out.println("ShoppingCartDemo.searchProduct "+val+ "  price is "+myProduct.price);

    }

    public void addProductToCart(String val) {
        String productId = PhasedTestManager.consume("product");
        System.out.println("ShoppingCartDemo.addProductToCart "+val);

        ShoppingBasket.addToShoppingBasket(productId);
        PhasedTestManager.produce("cart","cart"+val);
    }

    public void checkout(String val) {
        PhasedTestManager.consume("authToken");
        PhasedTestManager.consume("cart");
        String productId = PhasedTestManager.consume("product");
        System.out.println("ShoppingCartDemo.checkout "+val);

        int searchedPrice = Integer.parseInt(PhasedTestManager.consume("productPrice"));
        int paidPrice = ShoppingBasket.payForProduct(productId);

        Assert.assertEquals(paidPrice,searchedPrice,"We should have the same price as before");
    }
}
