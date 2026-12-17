package com.hbm.inventory;
import com.hbm.util.BobMathUtil;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ShortNumberNegativeRegressionTest {
 @Test void negativeThousandUsesSameUnitAsPositive(){assertEquals("-"+BobMathUtil.getShortNumber(100_001),BobMathUtil.getShortNumber(-100_001));}
 @Test void negativeMillionUsesSameUnitAsPositive(){assertEquals("-"+BobMathUtil.getShortNumber(2_000_000),BobMathUtil.getShortNumber(-2_000_000));}
 @Test void smallNegativeValuesRemainExact(){assertEquals("-999",BobMathUtil.getShortNumber(-999));}
 @Test void minimumLongDoesNotOverflowMagnitude(){assertEquals("-INFINITE",BobMathUtil.getShortNumber(Long.MIN_VALUE));}
}