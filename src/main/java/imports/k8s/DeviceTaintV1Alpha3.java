package imports.k8s;

/**
 * The device this taint is attached to has the "effect" on any claim which does not tolerate the taint and, through the claim, to pods using the claim.
 */
@javax.annotation.Generated(value = "jsii-pacmak/1.143.0 (build bc8772e)", date = "2026-11-29T12:54:12.979Z")
@software.amazon.jsii.Jsii(module = imports.k8s.$Module.class, fqn = "k8s.DeviceTaintV1Alpha3")
@software.amazon.jsii.Jsii.Proxy(DeviceTaintV1Alpha3.Jsii$Proxy.class)
public interface DeviceTaintV1Alpha3 extends software.amazon.jsii.JsiiSerializable {

    /**
     * The effect of the taint on claims that do not tolerate the taint and through such claims on the pods using them.
     * <p>
     * Valid effects are NoSchedule and NoExecute. PreferNoSchedule as used for nodes is not valid here.
     */
    @org.jetbrains.annotations.NotNull java.lang.String getEffect();

    /**
     * The taint key to be applied to a device.
     * <p>
     * Must be a label name.
     */
    @org.jetbrains.annotations.NotNull java.lang.String getKey();

    /**
     * TimeAdded represents the time at which the taint was added.
     * <p>
     * Added automatically during create or update if not set.
     */
    default @org.jetbrains.annotations.Nullable java.time.Instant getTimeAdded() {
        return null;
    }

    /**
     * The taint value corresponding to the taint key.
     * <p>
     * Must be a label value.
     */
    default @org.jetbrains.annotations.Nullable java.lang.String getValue() {
        return null;
    }

    /**
     * @return a {@link Builder} of {@link DeviceTaintV1Alpha3}
     */
    static Builder builder() {
        return new Builder();
    }
    /**
     * A builder for {@link DeviceTaintV1Alpha3}
     */
    public static final class Builder implements software.amazon.jsii.Builder<DeviceTaintV1Alpha3> {
        java.lang.String effect;
        java.lang.String key;
        java.time.Instant timeAdded;
        java.lang.String value;

        /**
         * Sets the value of {@link DeviceTaintV1Alpha3#getEffect}
         * @param effect The effect of the taint on claims that do not tolerate the taint and through such claims on the pods using them. This parameter is required.
         *               Valid effects are NoSchedule and NoExecute. PreferNoSchedule as used for nodes is not valid here.
         * @return {@code this}
         */
        public Builder effect(java.lang.String effect) {
            this.effect = effect;
            return this;
        }

        /**
         * Sets the value of {@link DeviceTaintV1Alpha3#getKey}
         * @param key The taint key to be applied to a device. This parameter is required.
         *            Must be a label name.
         * @return {@code this}
         */
        public Builder key(java.lang.String key) {
            this.key = key;
            return this;
        }

        /**
         * Sets the value of {@link DeviceTaintV1Alpha3#getTimeAdded}
         * @param timeAdded TimeAdded represents the time at which the taint was added.
         *                  Added automatically during create or update if not set.
         * @return {@code this}
         */
        public Builder timeAdded(java.time.Instant timeAdded) {
            this.timeAdded = timeAdded;
            return this;
        }

        /**
         * Sets the value of {@link DeviceTaintV1Alpha3#getValue}
         * @param value The taint value corresponding to the taint key.
         *              Must be a label value.
         * @return {@code this}
         */
        public Builder value(java.lang.String value) {
            this.value = value;
            return this;
        }

        /**
         * Builds the configured instance.
         * @return a new instance of {@link DeviceTaintV1Alpha3}
         * @throws NullPointerException if any required attribute was not provided
         */
        @Override
        public DeviceTaintV1Alpha3 build() {
            return new Jsii$Proxy(this);
        }
    }

    /**
     * An implementation for {@link DeviceTaintV1Alpha3}
     */
    @software.amazon.jsii.Internal
    final class Jsii$Proxy extends software.amazon.jsii.JsiiObject implements DeviceTaintV1Alpha3 {
        private final java.lang.String effect;
        private final java.lang.String key;
        private final java.time.Instant timeAdded;
        private final java.lang.String value;

        /**
         * Constructor that initializes the object based on values retrieved from the JsiiObject.
         * @param objRef Reference to the JSII managed object.
         */
        protected Jsii$Proxy(final software.amazon.jsii.JsiiObjectRef objRef) {
            super(objRef);
            this.effect = software.amazon.jsii.Kernel.get(this, "effect", software.amazon.jsii.NativeType.forClass(java.lang.String.class));
            this.key = software.amazon.jsii.Kernel.get(this, "key", software.amazon.jsii.NativeType.forClass(java.lang.String.class));
            this.timeAdded = software.amazon.jsii.Kernel.get(this, "timeAdded", software.amazon.jsii.NativeType.forClass(java.time.Instant.class));
            this.value = software.amazon.jsii.Kernel.get(this, "value", software.amazon.jsii.NativeType.forClass(java.lang.String.class));
        }

        /**
         * Constructor that initializes the object based on literal property values passed by the {@link Builder}.
         */
        protected Jsii$Proxy(final Builder builder) {
            super(software.amazon.jsii.JsiiObject.InitializationMode.JSII);
            this.effect = java.util.Objects.requireNonNull(builder.effect, "effect is required");
            this.key = java.util.Objects.requireNonNull(builder.key, "key is required");
            this.timeAdded = builder.timeAdded;
            this.value = builder.value;
        }

        @Override
        public final java.lang.String getEffect() {
            return this.effect;
        }

        @Override
        public final java.lang.String getKey() {
            return this.key;
        }

        @Override
        public final java.time.Instant getTimeAdded() {
            return this.timeAdded;
        }

        @Override
        public final java.lang.String getValue() {
            return this.value;
        }

        @Override
        @software.amazon.jsii.Internal
        public com.fasterxml.jackson.databind.JsonNode $jsii$toJson() {
            final com.fasterxml.jackson.databind.ObjectMapper om = software.amazon.jsii.JsiiObjectMapper.INSTANCE;
            final com.fasterxml.jackson.databind.node.ObjectNode data = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();

            data.set("effect", om.valueToTree(this.getEffect()));
            data.set("key", om.valueToTree(this.getKey()));
            if (this.getTimeAdded() != null) {
                data.set("timeAdded", om.valueToTree(this.getTimeAdded()));
            }
            if (this.getValue() != null) {
                data.set("value", om.valueToTree(this.getValue()));
            }

            final com.fasterxml.jackson.databind.node.ObjectNode struct = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            struct.set("fqn", om.valueToTree("k8s.DeviceTaintV1Alpha3"));
            struct.set("data", data);

            final com.fasterxml.jackson.databind.node.ObjectNode obj = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            obj.set("$jsii.struct", struct);

            return obj;
        }

        @Override
        public final boolean equals(final java.lang.Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;

            DeviceTaintV1Alpha3.Jsii$Proxy that = (DeviceTaintV1Alpha3.Jsii$Proxy) o;

            if (!effect.equals(that.effect)) return false;
            if (!key.equals(that.key)) return false;
            if (this.timeAdded != null ? !this.timeAdded.equals(that.timeAdded) : that.timeAdded != null) return false;
            return this.value != null ? this.value.equals(that.value) : that.value == null;
        }

        @Override
        public final int hashCode() {
            int result = this.effect.hashCode();
            result = 31 * result + (this.key.hashCode());
            result = 31 * result + (this.timeAdded != null ? this.timeAdded.hashCode() : 0);
            result = 31 * result + (this.value != null ? this.value.hashCode() : 0);
            return result;
        }
    }
}
