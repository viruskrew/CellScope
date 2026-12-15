package app.cookietools.cellscope;

import java.math.BigDecimal;
final class Tuning {
    static int parse(String raw){
        String value=raw.trim().replace(',','.');
        if(!value.matches("[0-9]{1,4}([.][0-9]{0,3})?"))return -1;
        int khz=new BigDecimal(value).movePointRight(3).intValueExact();
        return khz>=1000&&khz<=6000000?khz:-1;
    }
}
