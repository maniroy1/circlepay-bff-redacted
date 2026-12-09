package com.tapup.user_bff.utils;

import com.tapup.user_bff.configuration.ApplicationException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class DiscountUtils {


    // To handle public discount
    public Double calculateDiscountedAmount(String phoneNumber, String discountCode, Double amount) throws ApplicationException {

        if(StringUtils.isEmpty(discountCode))
            return 0D;

        if(amount == null || amount == 0D)
            return 0D;

        if(StringUtils.isEmpty(phoneNumber))
            throw new ApplicationException("User detail is missing.", HttpStatus.BAD_REQUEST);

        String phoneString = "";
        int discountNumber = 0;

        String last4Digits = phoneNumber.substring(phoneNumber.length() - 4);

        if(discountCode.contains("CIRCLEPAY")) {
            try {
                phoneString = discountCode.substring(9, 13);
                discountNumber = Integer.parseInt(discountCode.substring(13));
            } catch (IndexOutOfBoundsException | NumberFormatException e) {
                throw new ApplicationException("Discount code is not valid.", HttpStatus.BAD_REQUEST);
            }

            if(!phoneString.equalsIgnoreCase(last4Digits))
                throw new ApplicationException("Discount code is not valid.", HttpStatus.BAD_REQUEST);

            if(discountNumber > 10 || discountNumber < 1)
                throw new ApplicationException("Discount code is not valid.", HttpStatus.BAD_REQUEST);

        } else if(discountCode.contains("AUTOPAY")) {

            try {
                phoneString = discountCode.substring(7, 11);
                discountNumber = Integer.parseInt(discountCode.substring(11));
            } catch (IndexOutOfBoundsException | NumberFormatException e) {
                throw new ApplicationException("Discount code is not valid.", HttpStatus.BAD_REQUEST);
            }


            if(discountNumber > 20 || discountNumber < 11)
                throw new ApplicationException("Discount code is not valid.", HttpStatus.BAD_REQUEST);

        } else if (discountCode.contains("SPECIAL")) {

            try {
                phoneString = discountCode.substring(7, 11);
                discountNumber = Integer.parseInt(discountCode.substring(11));
            } catch (IndexOutOfBoundsException | NumberFormatException e) {
                throw new ApplicationException("Discount code is not valid.", HttpStatus.BAD_REQUEST);
            }
            if(!phoneString.equalsIgnoreCase(last4Digits))
                throw new ApplicationException("Discount code is not valid.", HttpStatus.BAD_REQUEST);

            if(discountNumber > 30 || discountNumber < 21)
                throw new ApplicationException("Discount code is not valid.", HttpStatus.BAD_REQUEST);

        } else
            throw new ApplicationException("Discount code is not valid.", HttpStatus.BAD_REQUEST);

        return (amount * discountNumber) / 100;
    }


    public Double calculateDiscountAmountWithoutValidation(String discountCode, Double amount) throws ApplicationException {

        if(StringUtils.isEmpty(discountCode))
            return 0D;

        if(amount == null || amount == 0D)
            return 0D;

        int discountNumber = 0;


        if(discountCode.contains("CIRCLEPAY")) {
            try {
                discountNumber = Integer.parseInt(discountCode.substring(13));
            } catch (IndexOutOfBoundsException | NumberFormatException e) {
                throw new ApplicationException("Discount code is not valid.", HttpStatus.BAD_REQUEST);
            }

        } else if(discountCode.contains("AUTOPAY")) {

            try {
                discountNumber = Integer.parseInt(discountCode.substring(11));
            } catch (IndexOutOfBoundsException | NumberFormatException e) {
                throw new ApplicationException("Discount code is not valid.", HttpStatus.BAD_REQUEST);
            }

        } else if (discountCode.contains("SPECIAL")) {

            try {
                discountNumber = Integer.parseInt(discountCode.substring(11));
            } catch (IndexOutOfBoundsException | NumberFormatException e) {
                throw new ApplicationException("Discount code is not valid.", HttpStatus.BAD_REQUEST);
            }

        } else
            throw new ApplicationException("Discount code is not valid.", HttpStatus.BAD_REQUEST);

        return (amount * discountNumber) / 100;
    }



    public Boolean isMembershipDiscount(String discountCode) {
        return (StringUtils.isNotEmpty(discountCode))
                && (!discountCode.contains("CIRCLEPAY")
                && !discountCode.contains("AUTOPAY")
                && !discountCode.contains("SPECIAL"));
    }

    public Boolean isRecurringDiscount(String discountCode) {
        return (StringUtils.isNotEmpty(discountCode))
                && (discountCode.contains("CIRCLEPAY")
                || discountCode.contains("AUTOPAY")
                || discountCode.contains("SPECIAL"));
    }

}
