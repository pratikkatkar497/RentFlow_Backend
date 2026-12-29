
package com.RentFlow.service.Impl;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.request.SubscriptionPlanRequestDTO;
import com.RentFlow.dto.response.SubscriptionPlanResponseDTO;
import com.RentFlow.entity.SubscriptionPlan;
import com.RentFlow.exception.BadRequestException;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.PaymentOrderRepository;
import com.RentFlow.repository.SubscriptionPlanRepository;
import com.RentFlow.repository.SubscriptionRepository;
import com.RentFlow.service.SubscriptionPlanService;

@Service
@Transactional
public class SubscriptionPlanServiceImpl
        implements SubscriptionPlanService {

    private final SubscriptionPlanRepository subscriptionPlanRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PaymentOrderRepository paymentOrderRepository;

    public SubscriptionPlanServiceImpl(
            SubscriptionPlanRepository subscriptionPlanRepository,
            SubscriptionRepository subscriptionRepository,
            PaymentOrderRepository paymentOrderRepository) {

        this.subscriptionPlanRepository = subscriptionPlanRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.paymentOrderRepository = paymentOrderRepository;
    }

    @Override
    public SubscriptionPlanResponseDTO createPlan(
            SubscriptionPlanRequestDTO request) {

        String name = request.getName() == null
                ? ""
                : request.getName().trim();

        if (name.isEmpty()) {
            throw new BadRequestException(
                    "Subscription plan name is required.");
        }

        if (subscriptionPlanRepository.existsByName(name)) {
            throw new BadRequestException(
                    "Subscription plan already exists.");
        }

        SubscriptionPlan plan = new SubscriptionPlan();
        plan.setName(name);
        plan.setPrice(request.getPrice());
        plan.setBillingCycle(request.getBillingCycle());
        plan.setMaxProperties(request.getMaxProperties());
        plan.setMaxTenants(request.getMaxTenants());
        plan.setMaxUnits(request.getMaxUnits());
        plan.setMaxUsers(request.getMaxUsers());
        plan.setActive(true);

        SubscriptionPlan savedPlan =
                subscriptionPlanRepository.save(plan);

        return mapToResponse(savedPlan);
    }

    @Override
    @Transactional(readOnly = true)
    public SubscriptionPlanResponseDTO getPlanById(Long id) {
        return mapToResponse(findPlanOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubscriptionPlanResponseDTO> getAllActivePlans() {
        return subscriptionPlanRepository.findByActiveTrue()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubscriptionPlanResponseDTO> getAllPlans() {
        return subscriptionPlanRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public SubscriptionPlanResponseDTO updatePlan(
            Long id,
            SubscriptionPlanRequestDTO request) {

        SubscriptionPlan plan = findPlanOrThrow(id);

        /*
         * FREE plan:
         * Only resource limits can be updated.
         * Name, price, billing cycle and active status remain protected.
         */
        if (isFreePlan(plan)) {

            validateFreePlanLimits(request);

            plan.setMaxProperties(request.getMaxProperties());
            plan.setMaxUnits(request.getMaxUnits());
            plan.setMaxTenants(request.getMaxTenants());
            plan.setMaxUsers(request.getMaxUsers());

            return mapToResponse(
                    subscriptionPlanRepository.save(plan));
        }

        /*
         * Paid plans retain their existing update behavior.
         */
        String requestedName = request.getName() == null
                ? ""
                : request.getName().trim();

        if (requestedName.isEmpty()) {
            throw new BadRequestException(
                    "Subscription plan name is required.");
        }

        if (!Objects.equals(plan.getName(), requestedName)
                && subscriptionPlanRepository.existsByName(requestedName)) {

            throw new BadRequestException(
                    "Subscription plan name already exists.");
        }

        plan.setName(requestedName);
        plan.setPrice(request.getPrice());
        plan.setBillingCycle(request.getBillingCycle());
        plan.setMaxProperties(request.getMaxProperties());
        plan.setMaxTenants(request.getMaxTenants());
        plan.setMaxUnits(request.getMaxUnits());
        plan.setMaxUsers(request.getMaxUsers());

        return mapToResponse(
                subscriptionPlanRepository.save(plan));
    }

    private void validateFreePlanLimits(
            SubscriptionPlanRequestDTO request) {

        if (request.getMaxProperties() == null
                || request.getMaxProperties() < 1) {
            throw new BadRequestException(
                    "Maximum properties must be at least 1.");
        }

        if (request.getMaxUnits() == null
                || request.getMaxUnits() < 1) {
            throw new BadRequestException(
                    "Maximum units must be at least 1.");
        }

        if (request.getMaxTenants() == null
                || request.getMaxTenants() < 1) {
            throw new BadRequestException(
                    "Maximum tenants must be at least 1.");
        }

        if (request.getMaxUsers() == null
                || request.getMaxUsers() < 1) {
            throw new BadRequestException(
                    "Maximum staff users must be at least 1.");
        }
    }

    @Override
    public void deactivatePlan(Long id) {

        SubscriptionPlan plan = findPlanOrThrow(id);

        if (isFreePlan(plan)) {
            throw new BadRequestException(
                    "The FREE plan cannot be deactivated.");
        }

        if (Boolean.FALSE.equals(plan.getActive())) {
            throw new BadRequestException(
                    "Subscription plan is already inactive.");
        }

        plan.setActive(false);
        subscriptionPlanRepository.save(plan);
    }

    @Override
    @Transactional
    public void reactivatePlan(Long id) {

        SubscriptionPlan plan = findPlanOrThrow(id);

        if (isFreePlan(plan)) {
            throw new BadRequestException(
                    "The FREE plan cannot be reactivated.");
        }

        if (Boolean.TRUE.equals(plan.getActive())) {
            throw new BadRequestException(
                    "Subscription plan is already active.");
        }

        plan.setActive(true);
        subscriptionPlanRepository.save(plan);
    }

    @Override
    @Transactional
    public void deletePlan(Long id) {

        SubscriptionPlan plan = findPlanOrThrow(id);

        if (isFreePlan(plan)) {
            throw new BadRequestException(
                    "The FREE plan cannot be deleted.");
        }

        if (Boolean.TRUE.equals(plan.getActive())) {
            throw new BadRequestException(
                    "Deactivate the plan before deleting it.");
        }

        if (subscriptionRepository.existsByPlan_Id(id)) {
            throw new BadRequestException(
                    "Cannot delete a plan that has subscriptions.");
        }

        if (paymentOrderRepository.existsByPlan_Id(id)) {
            throw new BadRequestException(
                    "Cannot delete a plan referenced by payment orders.");
        }

        subscriptionPlanRepository.delete(plan);
    }

    private SubscriptionPlan findPlanOrThrow(Long id) {

        return subscriptionPlanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Subscription plan not found with id: " + id));
    }

    private boolean isFreePlan(SubscriptionPlan plan) {

        return plan.getName() != null
                && "FREE".equalsIgnoreCase(plan.getName().trim());
    }

    private SubscriptionPlanResponseDTO mapToResponse(
            SubscriptionPlan plan) {

        return new SubscriptionPlanResponseDTO(
                plan.getId(),
                plan.getName(),
                plan.getPrice(),
                plan.getBillingCycle(),
                plan.getMaxProperties(),
                plan.getMaxTenants(),
                plan.getMaxUnits(),
                plan.getMaxUsers(),
                plan.getActive());
    }
}
