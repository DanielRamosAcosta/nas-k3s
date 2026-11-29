package imports.k8s;

/**
 * Mutation specifies the CEL expression which is used to apply the Mutation.
 */
@javax.annotation.Generated(value = "jsii-pacmak/1.143.0 (build bc8772e)", date = "2026-11-29T12:54:13.056Z")
@software.amazon.jsii.Jsii(module = imports.k8s.$Module.class, fqn = "k8s.MutationV1Alpha1")
@software.amazon.jsii.Jsii.Proxy(MutationV1Alpha1.Jsii$Proxy.class)
public interface MutationV1Alpha1 extends software.amazon.jsii.JsiiSerializable {

    /**
     * patchType indicates the patch strategy used.
     * <p>
     * Allowed values are "ApplyConfiguration" and "JSONPatch". Required.
     */
    @org.jetbrains.annotations.NotNull java.lang.String getPatchType();

    /**
     * applyConfiguration defines the desired configuration values of an object.
     * <p>
     * The configuration is applied to the admission object using <a href="https://github.com/kubernetes-sigs/structured-merge-diff">structured merge diff</a>. A CEL expression is used to create apply configuration.
     */
    default @org.jetbrains.annotations.Nullable imports.k8s.ApplyConfigurationV1Alpha1 getApplyConfiguration() {
        return null;
    }

    /**
     * jsonPatch defines a <a href="https://jsonpatch.com/">JSON patch</a> operation to perform a mutation to the object. A CEL expression is used to create the JSON patch.
     */
    default @org.jetbrains.annotations.Nullable imports.k8s.JsonPatchV1Alpha1 getJsonPatch() {
        return null;
    }

    /**
     * @return a {@link Builder} of {@link MutationV1Alpha1}
     */
    static Builder builder() {
        return new Builder();
    }
    /**
     * A builder for {@link MutationV1Alpha1}
     */
    public static final class Builder implements software.amazon.jsii.Builder<MutationV1Alpha1> {
        java.lang.String patchType;
        imports.k8s.ApplyConfigurationV1Alpha1 applyConfiguration;
        imports.k8s.JsonPatchV1Alpha1 jsonPatch;

        /**
         * Sets the value of {@link MutationV1Alpha1#getPatchType}
         * @param patchType patchType indicates the patch strategy used. This parameter is required.
         *                  Allowed values are "ApplyConfiguration" and "JSONPatch". Required.
         * @return {@code this}
         */
        public Builder patchType(java.lang.String patchType) {
            this.patchType = patchType;
            return this;
        }

        /**
         * Sets the value of {@link MutationV1Alpha1#getApplyConfiguration}
         * @param applyConfiguration applyConfiguration defines the desired configuration values of an object.
         *                           The configuration is applied to the admission object using <a href="https://github.com/kubernetes-sigs/structured-merge-diff">structured merge diff</a>. A CEL expression is used to create apply configuration.
         * @return {@code this}
         */
        public Builder applyConfiguration(imports.k8s.ApplyConfigurationV1Alpha1 applyConfiguration) {
            this.applyConfiguration = applyConfiguration;
            return this;
        }

        /**
         * Sets the value of {@link MutationV1Alpha1#getJsonPatch}
         * @param jsonPatch jsonPatch defines a <a href="https://jsonpatch.com/">JSON patch</a> operation to perform a mutation to the object. A CEL expression is used to create the JSON patch.
         * @return {@code this}
         */
        public Builder jsonPatch(imports.k8s.JsonPatchV1Alpha1 jsonPatch) {
            this.jsonPatch = jsonPatch;
            return this;
        }

        /**
         * Builds the configured instance.
         * @return a new instance of {@link MutationV1Alpha1}
         * @throws NullPointerException if any required attribute was not provided
         */
        @Override
        public MutationV1Alpha1 build() {
            return new Jsii$Proxy(this);
        }
    }

    /**
     * An implementation for {@link MutationV1Alpha1}
     */
    @software.amazon.jsii.Internal
    final class Jsii$Proxy extends software.amazon.jsii.JsiiObject implements MutationV1Alpha1 {
        private final java.lang.String patchType;
        private final imports.k8s.ApplyConfigurationV1Alpha1 applyConfiguration;
        private final imports.k8s.JsonPatchV1Alpha1 jsonPatch;

        /**
         * Constructor that initializes the object based on values retrieved from the JsiiObject.
         * @param objRef Reference to the JSII managed object.
         */
        protected Jsii$Proxy(final software.amazon.jsii.JsiiObjectRef objRef) {
            super(objRef);
            this.patchType = software.amazon.jsii.Kernel.get(this, "patchType", software.amazon.jsii.NativeType.forClass(java.lang.String.class));
            this.applyConfiguration = software.amazon.jsii.Kernel.get(this, "applyConfiguration", software.amazon.jsii.NativeType.forClass(imports.k8s.ApplyConfigurationV1Alpha1.class));
            this.jsonPatch = software.amazon.jsii.Kernel.get(this, "jsonPatch", software.amazon.jsii.NativeType.forClass(imports.k8s.JsonPatchV1Alpha1.class));
        }

        /**
         * Constructor that initializes the object based on literal property values passed by the {@link Builder}.
         */
        protected Jsii$Proxy(final Builder builder) {
            super(software.amazon.jsii.JsiiObject.InitializationMode.JSII);
            this.patchType = java.util.Objects.requireNonNull(builder.patchType, "patchType is required");
            this.applyConfiguration = builder.applyConfiguration;
            this.jsonPatch = builder.jsonPatch;
        }

        @Override
        public final java.lang.String getPatchType() {
            return this.patchType;
        }

        @Override
        public final imports.k8s.ApplyConfigurationV1Alpha1 getApplyConfiguration() {
            return this.applyConfiguration;
        }

        @Override
        public final imports.k8s.JsonPatchV1Alpha1 getJsonPatch() {
            return this.jsonPatch;
        }

        @Override
        @software.amazon.jsii.Internal
        public com.fasterxml.jackson.databind.JsonNode $jsii$toJson() {
            final com.fasterxml.jackson.databind.ObjectMapper om = software.amazon.jsii.JsiiObjectMapper.INSTANCE;
            final com.fasterxml.jackson.databind.node.ObjectNode data = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();

            data.set("patchType", om.valueToTree(this.getPatchType()));
            if (this.getApplyConfiguration() != null) {
                data.set("applyConfiguration", om.valueToTree(this.getApplyConfiguration()));
            }
            if (this.getJsonPatch() != null) {
                data.set("jsonPatch", om.valueToTree(this.getJsonPatch()));
            }

            final com.fasterxml.jackson.databind.node.ObjectNode struct = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            struct.set("fqn", om.valueToTree("k8s.MutationV1Alpha1"));
            struct.set("data", data);

            final com.fasterxml.jackson.databind.node.ObjectNode obj = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            obj.set("$jsii.struct", struct);

            return obj;
        }

        @Override
        public final boolean equals(final java.lang.Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;

            MutationV1Alpha1.Jsii$Proxy that = (MutationV1Alpha1.Jsii$Proxy) o;

            if (!patchType.equals(that.patchType)) return false;
            if (this.applyConfiguration != null ? !this.applyConfiguration.equals(that.applyConfiguration) : that.applyConfiguration != null) return false;
            return this.jsonPatch != null ? this.jsonPatch.equals(that.jsonPatch) : that.jsonPatch == null;
        }

        @Override
        public final int hashCode() {
            int result = this.patchType.hashCode();
            result = 31 * result + (this.applyConfiguration != null ? this.applyConfiguration.hashCode() : 0);
            result = 31 * result + (this.jsonPatch != null ? this.jsonPatch.hashCode() : 0);
            return result;
        }
    }
}
