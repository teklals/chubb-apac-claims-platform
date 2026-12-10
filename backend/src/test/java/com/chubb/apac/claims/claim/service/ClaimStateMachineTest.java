package com.chubb.apac.claims.claim.service;

import com.chubb.apac.claims.claim.entity.ClaimStatus;
import com.chubb.apac.claims.common.exception.InvalidStateTransitionException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClaimStateMachineTest {

    private final ClaimStateMachine stateMachine = new ClaimStateMachine();

    @Test
    void shouldAllowValidLifecycleTransitions() {
        assertThatCode(() -> stateMachine.validateTransition(ClaimStatus.SUBMITTED, ClaimStatus.ASSIGNED))
                .doesNotThrowAnyException();
        assertThatCode(() -> stateMachine.validateTransition(ClaimStatus.ASSIGNED, ClaimStatus.UNDER_REVIEW))
                .doesNotThrowAnyException();
        assertThatCode(() -> stateMachine.validateTransition(ClaimStatus.UNDER_REVIEW, ClaimStatus.MORE_INFO_REQUIRED))
                .doesNotThrowAnyException();
        assertThatCode(() -> stateMachine.validateTransition(ClaimStatus.MORE_INFO_REQUIRED, ClaimStatus.UNDER_REVIEW))
                .doesNotThrowAnyException();
        assertThatCode(() -> stateMachine.validateTransition(ClaimStatus.UNDER_REVIEW, ClaimStatus.APPROVED))
                .doesNotThrowAnyException();
        assertThatCode(() -> stateMachine.validateTransition(ClaimStatus.UNDER_REVIEW, ClaimStatus.REJECTED))
                .doesNotThrowAnyException();
        assertThatCode(() -> stateMachine.validateTransition(ClaimStatus.APPROVED, ClaimStatus.SETTLED))
                .doesNotThrowAnyException();
    }

    @Test
    void shouldRejectInvalidTransitions() {
        assertThatThrownBy(() -> stateMachine.validateTransition(ClaimStatus.SUBMITTED, ClaimStatus.APPROVED))
                .isInstanceOf(InvalidStateTransitionException.class);
        assertThatThrownBy(() -> stateMachine.validateTransition(ClaimStatus.SUBMITTED, ClaimStatus.SETTLED))
                .isInstanceOf(InvalidStateTransitionException.class);
        assertThatThrownBy(() -> stateMachine.validateTransition(ClaimStatus.REJECTED, ClaimStatus.APPROVED))
                .isInstanceOf(InvalidStateTransitionException.class);
        assertThatThrownBy(() -> stateMachine.validateTransition(ClaimStatus.SETTLED, ClaimStatus.UNDER_REVIEW))
                .isInstanceOf(InvalidStateTransitionException.class);
    }
}
