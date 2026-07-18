package com.bankflow.transfer.client;

import com.bankflow.transfer.dto.BalanceChangeDtos.BalanceChangeRequest;
import com.bankflow.transfer.dto.BalanceChangeDtos.BalanceChangeResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Declarative client for the account service. The logical name is resolved
 * through Eureka and load-balanced across instances.
 */
@FeignClient(name = "account-service", configuration = FeignErrorDecoderConfig.class)
public interface AccountClient {

    @PostMapping("/internal/accounts/debit")
    BalanceChangeResponse debit(@RequestBody BalanceChangeRequest request);

    @PostMapping("/internal/accounts/credit")
    BalanceChangeResponse credit(@RequestBody BalanceChangeRequest request);
}
