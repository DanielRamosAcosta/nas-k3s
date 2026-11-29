package imports.k8s;

/**
 * DeviceCapacity describes a quantity associated with a device.
 */
@javax.annotation.Generated(value = "jsii-pacmak/1.143.0 (build bc8772e)", date = "2026-11-29T12:54:12.975Z")
@software.amazon.jsii.Jsii(module = imports.k8s.$Module.class, fqn = "k8s.DeviceCapacityV1Beta2")
@software.amazon.jsii.Jsii.Proxy(DeviceCapacityV1Beta2.Jsii$Proxy.class)
public interface DeviceCapacityV1Beta2 extends software.amazon.jsii.JsiiSerializable {

    /**
     * Value defines how much of a certain device capacity is available.
     */
    @org.jetbrains.annotations.NotNull imports.k8s.Quantity getValue();

    /**
     * @return a {@link Builder} of {@link DeviceCapacityV1Beta2}
     */
    static Builder builder() {
        return new Builder();
    }
    /**
     * A builder for {@link DeviceCapacityV1Beta2}
     */
    public static final class Builder implements software.amazon.jsii.Builder<DeviceCapacityV1Beta2> {
        imports.k8s.Quantity value;

        /**
         * Sets the value of {@link DeviceCapacityV1Beta2#getValue}
         * @param value Value defines how much of a certain device capacity is available. This parameter is required.
         * @return {@code this}
         */
        public Builder value(imports.k8s.Quantity value) {
            this.value = value;
            return this;
        }

        /**
         * Builds the configured instance.
         * @return a new instance of {@link DeviceCapacityV1Beta2}
         * @throws NullPointerException if any required attribute was not provided
         */
        @Override
        public DeviceCapacityV1Beta2 build() {
            return new Jsii$Proxy(this);
        }
    }

    /**
     * An implementation for {@link DeviceCapacityV1Beta2}
     */
    @software.amazon.jsii.Internal
    final class Jsii$Proxy extends software.amazon.jsii.JsiiObject implements DeviceCapacityV1Beta2 {
        private final imports.k8s.Quantity value;

        /**
         * Constructor that initializes the object based on values retrieved from the JsiiObject.
         * @param objRef Reference to the JSII managed object.
         */
        protected Jsii$Proxy(final software.amazon.jsii.JsiiObjectRef objRef) {
            super(objRef);
            this.value = software.amazon.jsii.Kernel.get(this, "value", software.amazon.jsii.NativeType.forClass(imports.k8s.Quantity.class));
        }

        /**
         * Constructor that initializes the object based on literal property values passed by the {@link Builder}.
         */
        protected Jsii$Proxy(final Builder builder) {
            super(software.amazon.jsii.JsiiObject.InitializationMode.JSII);
            this.value = java.util.Objects.requireNonNull(builder.value, "value is required");
        }

        @Override
        public final imports.k8s.Quantity getValue() {
            return this.value;
        }

        @Override
        @software.amazon.jsii.Internal
        public com.fasterxml.jackson.databind.JsonNode $jsii$toJson() {
            final com.fasterxml.jackson.databind.ObjectMapper om = software.amazon.jsii.JsiiObjectMapper.INSTANCE;
            final com.fasterxml.jackson.databind.node.ObjectNode data = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();

            data.set("value", om.valueToTree(this.getValue()));

            final com.fasterxml.jackson.databind.node.ObjectNode struct = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            struct.set("fqn", om.valueToTree("k8s.DeviceCapacityV1Beta2"));
            struct.set("data", data);

            final com.fasterxml.jackson.databind.node.ObjectNode obj = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            obj.set("$jsii.struct", struct);

            return obj;
        }

        @Override
        public final boolean equals(final java.lang.Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;

            DeviceCapacityV1Beta2.Jsii$Proxy that = (DeviceCapacityV1Beta2.Jsii$Proxy) o;

            return this.value.equals(that.value);
        }

        @Override
        public final int hashCode() {
            int result = this.value.hashCode();
            return result;
        }
    }
}
