
package com.RentFlow.service.Impl;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.response.PageResponseDTO;
import com.RentFlow.dto.response.SubscriptionPurchaseHistoryDTO;
import com.RentFlow.enums.PaymentOrderStatus;
import com.RentFlow.repository.PaymentOrderRepository;
import com.RentFlow.service.AdminSubscriptionPurchaseService;

@Service
@Transactional(readOnly = true)
public class AdminSubscriptionPurchaseServiceImpl
        implements AdminSubscriptionPurchaseService {

    private final PaymentOrderRepository paymentOrderRepository;

    public AdminSubscriptionPurchaseServiceImpl(
            PaymentOrderRepository paymentOrderRepository) {
        this.paymentOrderRepository = paymentOrderRepository;
    }

    @Override
    public PageResponseDTO<SubscriptionPurchaseHistoryDTO>
            getSubscriptionPurchaseHistory(
                    int page,
                    int size,
                    PaymentOrderStatus status,
                    String search,
                    Long organizationId) {

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        String searchValue =
                search == null || search.trim().isEmpty()
                        ? null
                        : search.trim();

        Pageable pageable = PageRequest.of(
                safePage,
                safeSize,
                Sort.by(
                        Sort.Direction.DESC,
                        "createdAt"
                )
        );

        Page<SubscriptionPurchaseHistoryDTO> result;

        /*
         * Use separate repository methods.
         *
         * organizationId supplied:
         * Only that organization's transactions.
         *
         * organizationId null:
         * Global purchase history.
         */
        if (organizationId != null) {

            result =
                    paymentOrderRepository
                            .getOrganizationSubscriptionPurchaseHistory(
                                    organizationId,
                                    status,
                                    searchValue,
                                    pageable
                            );

        } else {

            result =
                    paymentOrderRepository
                            .getGlobalSubscriptionPurchaseHistory(
                                    status,
                                    searchValue,
                                    pageable
                            );
        }

        PageResponseDTO<SubscriptionPurchaseHistoryDTO> response =
                new PageResponseDTO<>();

        response.setContent(result.getContent());
        response.setPageNumber(result.getNumber());
        response.setPageSize(result.getSize());
        response.setTotalElements(result.getTotalElements());
        response.setTotalPages(result.getTotalPages());
        response.setFirst(result.isFirst());
        response.setLast(result.isLast());

        return response;
    }
}
