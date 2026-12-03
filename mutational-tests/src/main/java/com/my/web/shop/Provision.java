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

import java.util.Properties;

public class Provision {
    public static void main(String[] args) {
        resetSystem();
    }

    protected static void resetSystem() {
        Properties importedProperties = new Properties();
        importedProperties.put("phased-shuffledGroup_4_0", "113");
        importedProperties.put("phased-shuffledGroup_1_3", "119");
        importedProperties.put("phased-shuffledGroup_2_2", "137");
        importedProperties.put("phased-shuffledGroup_3_1", "71");
        importedProperties.put("phased-shuffledGroup_0_4", "101");
        importedProperties.put("phased-shuffledGroup_3_0", "76");
        importedProperties.put("phased-shuffledGroup_2_1", "52");
        importedProperties.put("phased-shuffledGroup_1_2", "47");
        importedProperties.put("phased-shuffledGroup_0_3", "93");
        importedProperties.put("phased-shuffledGroupNIE_1", "76");
        importedProperties.put("phased-shuffledGroupNIE_2", "52");
        importedProperties.put("phased-shuffledGroupNIE_3", "47");
        importedProperties.put("phased-shuffledGroupNIE_4", "47");
        importedProperties.put("phased-default", "44");
        importedProperties.put("phased-singleRun", "44");
        // Enumeration positions can differ between framework/JDK versions.
        for (int position = 1; position <= 3; position++) {
            importedProperties.put("PERMUTATIONAL_lestatct_" + position + "-3", "7");
            importedProperties.put("PERMUTATIONAL_stleatct_" + position + "-3", "11");
            importedProperties.put("PERMUTATIONAL_statlect_" + position + "-3", "13");
        }
        UpdateDB.updateSystem(importedProperties);
    }
}
