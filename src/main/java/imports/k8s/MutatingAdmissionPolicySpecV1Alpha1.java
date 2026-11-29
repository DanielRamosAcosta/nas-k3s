package imports.k8s;

/**
 * MutatingAdmissionPolicySpec is the specification of the desired behavior of the admission policy.
 */
@javax.annotation.Generated(value = "jsii-pacmak/1.143.0 (build bc8772e)", date = "2026-11-29T12:54:13.055Z")
@software.amazon.jsii.Jsii(module = imports.k8s.$Module.class, fqn = "k8s.MutatingAdmissionPolicySpecV1Alpha1")
@software.amazon.jsii.Jsii.Proxy(MutatingAdmissionPolicySpecV1Alpha1.Jsii$Proxy.class)
public interface MutatingAdmissionPolicySpecV1Alpha1 extends software.amazon.jsii.JsiiSerializable {

    /**
     * failurePolicy defines how to handle failures for the admission policy.
     * <p>
     * Failures can occur from CEL expression parse errors, type check errors, runtime errors and invalid or mis-configured policy definitions or bindings.
     * <p>
     * A policy is invalid if paramKind refers to a non-existent Kind. A binding is invalid if paramRef.name refers to a non-existent resource.
     * <p>
     * failurePolicy does not define how validations that evaluate to false are handled.
     * <p>
     * Allowed values are Ignore or Fail. Defaults to Fail.
     * <p>
     * Default: Fail.
     */
    default @org.jetbrains.annotations.Nullable java.lang.String getFailurePolicy() {
        return null;
    }

    /**
     * matchConditions is a list of conditions that must be met for a request to be validated.
     * <p>
     * Match conditions filter requests that have already been matched by the matchConstraints. An empty list of matchConditions matches all requests. There are a maximum of 64 match conditions allowed.
     * <p>
     * If a parameter object is provided, it can be accessed via the <code>params</code> handle in the same manner as validation expressions.
     * <p>
     * The exact matching logic is (in order):
     * <p>
     * <ol>
     * <li>If ANY matchCondition evaluates to FALSE, the policy is skipped.</li>
     * <li>If ALL matchConditions evaluate to TRUE, the policy is evaluated.</li>
     * <li>If any matchCondition evaluates to an error (but none are FALSE):</li>
     * </ol>
     * <p>
     * <ul>
     * <li>If failurePolicy=Fail, reject the request</li>
     * <li>If failurePolicy=Ignore, the policy is skipped</li>
     * </ul>
     */
    default @org.jetbrains.annotations.Nullable java.util.List<imports.k8s.MatchConditionV1Alpha1> getMatchConditions() {
        return null;
    }

    /**
     * matchConstraints specifies what resources this policy is designed to validate.
     * <p>
     * The MutatingAdmissionPolicy cares about a request if it matches <em>all</em> Constraints. However, in order to prevent clusters from being put into an unstable state that cannot be recovered from via the API MutatingAdmissionPolicy cannot match MutatingAdmissionPolicy and MutatingAdmissionPolicyBinding. The CREATE, UPDATE and CONNECT operations are allowed.  The DELETE operation may not be matched. '*' matches CREATE, UPDATE and CONNECT. Required.
     */
    default @org.jetbrains.annotations.Nullable imports.k8s.MatchResourcesV1Alpha1 getMatchConstraints() {
        return null;
    }

    /**
     * mutations contain operations to perform on matching objects.
     * <p>
     * mutations may not be empty; a minimum of one mutation is required. mutations are evaluated in order, and are reinvoked according to the reinvocationPolicy. The mutations of a policy are invoked for each binding of this policy and reinvocation of mutations occurs on a per binding basis.
     */
    default @org.jetbrains.annotations.Nullable java.util.List<imports.k8s.MutationV1Alpha1> getMutations() {
        return null;
    }

    /**
     * paramKind specifies the kind of resources used to parameterize this policy.
     * <p>
     * If absent, there are no parameters for this policy and the param CEL variable will not be provided to validation expressions. If paramKind refers to a non-existent kind, this policy definition is mis-configured and the FailurePolicy is applied. If paramKind is specified but paramRef is unset in MutatingAdmissionPolicyBinding, the params variable will be null.
     */
    default @org.jetbrains.annotations.Nullable imports.k8s.ParamKindV1Alpha1 getParamKind() {
        return null;
    }

    /**
     * reinvocationPolicy indicates whether mutations may be called multiple times per MutatingAdmissionPolicyBinding as part of a single admission evaluation.
     * <p>
     * Allowed values are "Never" and "IfNeeded".
     * <p>
     * Never: These mutations will not be called more than once per binding in a single admission evaluation.
     * <p>
     * IfNeeded: These mutations may be invoked more than once per binding for a single admission request and there is no guarantee of order with respect to other admission plugins, admission webhooks, bindings of this policy and admission policies.  Mutations are only reinvoked when mutations change the object after this mutation is invoked. Required.
     */
    default @org.jetbrains.annotations.Nullable java.lang.String getReinvocationPolicy() {
        return null;
    }

    /**
     * variables contain definitions of variables that can be used in composition of other expressions.
     * <p>
     * Each variable is defined as a named CEL expression. The variables defined here will be available under <code>variables</code> in other expressions of the policy except matchConditions because matchConditions are evaluated before the rest of the policy.
     * <p>
     * The expression of a variable can refer to other variables defined earlier in the list but not those after. Thus, variables must be sorted by the order of first appearance and acyclic.
     */
    default @org.jetbrains.annotations.Nullable java.util.List<imports.k8s.VariableV1Alpha1> getVariables() {
        return null;
    }

    /**
     * @return a {@link Builder} of {@link MutatingAdmissionPolicySpecV1Alpha1}
     */
    static Builder builder() {
        return new Builder();
    }
    /**
     * A builder for {@link MutatingAdmissionPolicySpecV1Alpha1}
     */
    public static final class Builder implements software.amazon.jsii.Builder<MutatingAdmissionPolicySpecV1Alpha1> {
        java.lang.String failurePolicy;
        java.util.List<imports.k8s.MatchConditionV1Alpha1> matchConditions;
        imports.k8s.MatchResourcesV1Alpha1 matchConstraints;
        java.util.List<imports.k8s.MutationV1Alpha1> mutations;
        imports.k8s.ParamKindV1Alpha1 paramKind;
        java.lang.String reinvocationPolicy;
        java.util.List<imports.k8s.VariableV1Alpha1> variables;

        /**
         * Sets the value of {@link MutatingAdmissionPolicySpecV1Alpha1#getFailurePolicy}
         * @param failurePolicy failurePolicy defines how to handle failures for the admission policy.
         *                      Failures can occur from CEL expression parse errors, type check errors, runtime errors and invalid or mis-configured policy definitions or bindings.
         *                      <p>
         *                      A policy is invalid if paramKind refers to a non-existent Kind. A binding is invalid if paramRef.name refers to a non-existent resource.
         *                      <p>
         *                      failurePolicy does not define how validations that evaluate to false are handled.
         *                      <p>
         *                      Allowed values are Ignore or Fail. Defaults to Fail.
         * @return {@code this}
         */
        public Builder failurePolicy(java.lang.String failurePolicy) {
            this.failurePolicy = failurePolicy;
            return this;
        }

        /**
         * Sets the value of {@link MutatingAdmissionPolicySpecV1Alpha1#getMatchConditions}
         * @param matchConditions matchConditions is a list of conditions that must be met for a request to be validated.
         *                        Match conditions filter requests that have already been matched by the matchConstraints. An empty list of matchConditions matches all requests. There are a maximum of 64 match conditions allowed.
         *                        <p>
         *                        If a parameter object is provided, it can be accessed via the <code>params</code> handle in the same manner as validation expressions.
         *                        <p>
         *                        The exact matching logic is (in order):
         *                        <p>
         *                        <ol>
         *                        <li>If ANY matchCondition evaluates to FALSE, the policy is skipped.</li>
         *                        <li>If ALL matchConditions evaluate to TRUE, the policy is evaluated.</li>
         *                        <li>If any matchCondition evaluates to an error (but none are FALSE):</li>
         *                        </ol>
         *                        <p>
         *                        <ul>
         *                        <li>If failurePolicy=Fail, reject the request</li>
         *                        <li>If failurePolicy=Ignore, the policy is skipped</li>
         *                        </ul>
         * @return {@code this}
         */
        @SuppressWarnings("unchecked")
        public Builder matchConditions(java.util.List<? extends imports.k8s.MatchConditionV1Alpha1> matchConditions) {
            this.matchConditions = (java.util.List<imports.k8s.MatchConditionV1Alpha1>)matchConditions;
            return this;
        }

        /**
         * Sets the value of {@link MutatingAdmissionPolicySpecV1Alpha1#getMatchConstraints}
         * @param matchConstraints matchConstraints specifies what resources this policy is designed to validate.
         *                         The MutatingAdmissionPolicy cares about a request if it matches <em>all</em> Constraints. However, in order to prevent clusters from being put into an unstable state that cannot be recovered from via the API MutatingAdmissionPolicy cannot match MutatingAdmissionPolicy and MutatingAdmissionPolicyBinding. The CREATE, UPDATE and CONNECT operations are allowed.  The DELETE operation may not be matched. '*' matches CREATE, UPDATE and CONNECT. Required.
         * @return {@code this}
         */
        public Builder matchConstraints(imports.k8s.MatchResourcesV1Alpha1 matchConstraints) {
            this.matchConstraints = matchConstraints;
            return this;
        }

        /**
         * Sets the value of {@link MutatingAdmissionPolicySpecV1Alpha1#getMutations}
         * @param mutations mutations contain operations to perform on matching objects.
         *                  mutations may not be empty; a minimum of one mutation is required. mutations are evaluated in order, and are reinvoked according to the reinvocationPolicy. The mutations of a policy are invoked for each binding of this policy and reinvocation of mutations occurs on a per binding basis.
         * @return {@code this}
         */
        @SuppressWarnings("unchecked")
        public Builder mutations(java.util.List<? extends imports.k8s.MutationV1Alpha1> mutations) {
            this.mutations = (java.util.List<imports.k8s.MutationV1Alpha1>)mutations;
            return this;
        }

        /**
         * Sets the value of {@link MutatingAdmissionPolicySpecV1Alpha1#getParamKind}
         * @param paramKind paramKind specifies the kind of resources used to parameterize this policy.
         *                  If absent, there are no parameters for this policy and the param CEL variable will not be provided to validation expressions. If paramKind refers to a non-existent kind, this policy definition is mis-configured and the FailurePolicy is applied. If paramKind is specified but paramRef is unset in MutatingAdmissionPolicyBinding, the params variable will be null.
         * @return {@code this}
         */
        public Builder paramKind(imports.k8s.ParamKindV1Alpha1 paramKind) {
            this.paramKind = paramKind;
            return this;
        }

        /**
         * Sets the value of {@link MutatingAdmissionPolicySpecV1Alpha1#getReinvocationPolicy}
         * @param reinvocationPolicy reinvocationPolicy indicates whether mutations may be called multiple times per MutatingAdmissionPolicyBinding as part of a single admission evaluation.
         *                           Allowed values are "Never" and "IfNeeded".
         *                           <p>
         *                           Never: These mutations will not be called more than once per binding in a single admission evaluation.
         *                           <p>
         *                           IfNeeded: These mutations may be invoked more than once per binding for a single admission request and there is no guarantee of order with respect to other admission plugins, admission webhooks, bindings of this policy and admission policies.  Mutations are only reinvoked when mutations change the object after this mutation is invoked. Required.
         * @return {@code this}
         */
        public Builder reinvocationPolicy(java.lang.String reinvocationPolicy) {
            this.reinvocationPolicy = reinvocationPolicy;
            return this;
        }

        /**
         * Sets the value of {@link MutatingAdmissionPolicySpecV1Alpha1#getVariables}
         * @param variables variables contain definitions of variables that can be used in composition of other expressions.
         *                  Each variable is defined as a named CEL expression. The variables defined here will be available under <code>variables</code> in other expressions of the policy except matchConditions because matchConditions are evaluated before the rest of the policy.
         *                  <p>
         *                  The expression of a variable can refer to other variables defined earlier in the list but not those after. Thus, variables must be sorted by the order of first appearance and acyclic.
         * @return {@code this}
         */
        @SuppressWarnings("unchecked")
        public Builder variables(java.util.List<? extends imports.k8s.VariableV1Alpha1> variables) {
            this.variables = (java.util.List<imports.k8s.VariableV1Alpha1>)variables;
            return this;
        }

        /**
         * Builds the configured instance.
         * @return a new instance of {@link MutatingAdmissionPolicySpecV1Alpha1}
         * @throws NullPointerException if any required attribute was not provided
         */
        @Override
        public MutatingAdmissionPolicySpecV1Alpha1 build() {
            return new Jsii$Proxy(this);
        }
    }

    /**
     * An implementation for {@link MutatingAdmissionPolicySpecV1Alpha1}
     */
    @software.amazon.jsii.Internal
    final class Jsii$Proxy extends software.amazon.jsii.JsiiObject implements MutatingAdmissionPolicySpecV1Alpha1 {
        private final java.lang.String failurePolicy;
        private final java.util.List<imports.k8s.MatchConditionV1Alpha1> matchConditions;
        private final imports.k8s.MatchResourcesV1Alpha1 matchConstraints;
        private final java.util.List<imports.k8s.MutationV1Alpha1> mutations;
        private final imports.k8s.ParamKindV1Alpha1 paramKind;
        private final java.lang.String reinvocationPolicy;
        private final java.util.List<imports.k8s.VariableV1Alpha1> variables;

        /**
         * Constructor that initializes the object based on values retrieved from the JsiiObject.
         * @param objRef Reference to the JSII managed object.
         */
        protected Jsii$Proxy(final software.amazon.jsii.JsiiObjectRef objRef) {
            super(objRef);
            this.failurePolicy = software.amazon.jsii.Kernel.get(this, "failurePolicy", software.amazon.jsii.NativeType.forClass(java.lang.String.class));
            this.matchConditions = software.amazon.jsii.Kernel.get(this, "matchConditions", software.amazon.jsii.NativeType.listOf(software.amazon.jsii.NativeType.forClass(imports.k8s.MatchConditionV1Alpha1.class)));
            this.matchConstraints = software.amazon.jsii.Kernel.get(this, "matchConstraints", software.amazon.jsii.NativeType.forClass(imports.k8s.MatchResourcesV1Alpha1.class));
            this.mutations = software.amazon.jsii.Kernel.get(this, "mutations", software.amazon.jsii.NativeType.listOf(software.amazon.jsii.NativeType.forClass(imports.k8s.MutationV1Alpha1.class)));
            this.paramKind = software.amazon.jsii.Kernel.get(this, "paramKind", software.amazon.jsii.NativeType.forClass(imports.k8s.ParamKindV1Alpha1.class));
            this.reinvocationPolicy = software.amazon.jsii.Kernel.get(this, "reinvocationPolicy", software.amazon.jsii.NativeType.forClass(java.lang.String.class));
            this.variables = software.amazon.jsii.Kernel.get(this, "variables", software.amazon.jsii.NativeType.listOf(software.amazon.jsii.NativeType.forClass(imports.k8s.VariableV1Alpha1.class)));
        }

        /**
         * Constructor that initializes the object based on literal property values passed by the {@link Builder}.
         */
        @SuppressWarnings("unchecked")
        protected Jsii$Proxy(final Builder builder) {
            super(software.amazon.jsii.JsiiObject.InitializationMode.JSII);
            this.failurePolicy = builder.failurePolicy;
            this.matchConditions = (java.util.List<imports.k8s.MatchConditionV1Alpha1>)builder.matchConditions;
            this.matchConstraints = builder.matchConstraints;
            this.mutations = (java.util.List<imports.k8s.MutationV1Alpha1>)builder.mutations;
            this.paramKind = builder.paramKind;
            this.reinvocationPolicy = builder.reinvocationPolicy;
            this.variables = (java.util.List<imports.k8s.VariableV1Alpha1>)builder.variables;
        }

        @Override
        public final java.lang.String getFailurePolicy() {
            return this.failurePolicy;
        }

        @Override
        public final java.util.List<imports.k8s.MatchConditionV1Alpha1> getMatchConditions() {
            return this.matchConditions;
        }

        @Override
        public final imports.k8s.MatchResourcesV1Alpha1 getMatchConstraints() {
            return this.matchConstraints;
        }

        @Override
        public final java.util.List<imports.k8s.MutationV1Alpha1> getMutations() {
            return this.mutations;
        }

        @Override
        public final imports.k8s.ParamKindV1Alpha1 getParamKind() {
            return this.paramKind;
        }

        @Override
        public final java.lang.String getReinvocationPolicy() {
            return this.reinvocationPolicy;
        }

        @Override
        public final java.util.List<imports.k8s.VariableV1Alpha1> getVariables() {
            return this.variables;
        }

        @Override
        @software.amazon.jsii.Internal
        public com.fasterxml.jackson.databind.JsonNode $jsii$toJson() {
            final com.fasterxml.jackson.databind.ObjectMapper om = software.amazon.jsii.JsiiObjectMapper.INSTANCE;
            final com.fasterxml.jackson.databind.node.ObjectNode data = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();

            if (this.getFailurePolicy() != null) {
                data.set("failurePolicy", om.valueToTree(this.getFailurePolicy()));
            }
            if (this.getMatchConditions() != null) {
                data.set("matchConditions", om.valueToTree(this.getMatchConditions()));
            }
            if (this.getMatchConstraints() != null) {
                data.set("matchConstraints", om.valueToTree(this.getMatchConstraints()));
            }
            if (this.getMutations() != null) {
                data.set("mutations", om.valueToTree(this.getMutations()));
            }
            if (this.getParamKind() != null) {
                data.set("paramKind", om.valueToTree(this.getParamKind()));
            }
            if (this.getReinvocationPolicy() != null) {
                data.set("reinvocationPolicy", om.valueToTree(this.getReinvocationPolicy()));
            }
            if (this.getVariables() != null) {
                data.set("variables", om.valueToTree(this.getVariables()));
            }

            final com.fasterxml.jackson.databind.node.ObjectNode struct = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            struct.set("fqn", om.valueToTree("k8s.MutatingAdmissionPolicySpecV1Alpha1"));
            struct.set("data", data);

            final com.fasterxml.jackson.databind.node.ObjectNode obj = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            obj.set("$jsii.struct", struct);

            return obj;
        }

        @Override
        public final boolean equals(final java.lang.Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;

            MutatingAdmissionPolicySpecV1Alpha1.Jsii$Proxy that = (MutatingAdmissionPolicySpecV1Alpha1.Jsii$Proxy) o;

            if (this.failurePolicy != null ? !this.failurePolicy.equals(that.failurePolicy) : that.failurePolicy != null) return false;
            if (this.matchConditions != null ? !this.matchConditions.equals(that.matchConditions) : that.matchConditions != null) return false;
            if (this.matchConstraints != null ? !this.matchConstraints.equals(that.matchConstraints) : that.matchConstraints != null) return false;
            if (this.mutations != null ? !this.mutations.equals(that.mutations) : that.mutations != null) return false;
            if (this.paramKind != null ? !this.paramKind.equals(that.paramKind) : that.paramKind != null) return false;
            if (this.reinvocationPolicy != null ? !this.reinvocationPolicy.equals(that.reinvocationPolicy) : that.reinvocationPolicy != null) return false;
            return this.variables != null ? this.variables.equals(that.variables) : that.variables == null;
        }

        @Override
        public final int hashCode() {
            int result = this.failurePolicy != null ? this.failurePolicy.hashCode() : 0;
            result = 31 * result + (this.matchConditions != null ? this.matchConditions.hashCode() : 0);
            result = 31 * result + (this.matchConstraints != null ? this.matchConstraints.hashCode() : 0);
            result = 31 * result + (this.mutations != null ? this.mutations.hashCode() : 0);
            result = 31 * result + (this.paramKind != null ? this.paramKind.hashCode() : 0);
            result = 31 * result + (this.reinvocationPolicy != null ? this.reinvocationPolicy.hashCode() : 0);
            result = 31 * result + (this.variables != null ? this.variables.hashCode() : 0);
            return result;
        }
    }
}
