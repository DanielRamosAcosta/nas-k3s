package imports.k8s;

/**
 * DeviceCounterConsumption defines a set of counters that a device will consume from a CounterSet.
 */
@javax.annotation.Generated(value = "jsii-pacmak/1.143.0 (build bc8772e)", date = "2026-11-29T12:54:12.976Z")
@software.amazon.jsii.Jsii(module = imports.k8s.$Module.class, fqn = "k8s.DeviceCounterConsumptionV1Alpha3")
@software.amazon.jsii.Jsii.Proxy(DeviceCounterConsumptionV1Alpha3.Jsii$Proxy.class)
public interface DeviceCounterConsumptionV1Alpha3 extends software.amazon.jsii.JsiiSerializable {

    /**
     * Counters defines the Counter that will be consumed by the device.
     * <p>
     * The maximum number counters in a device is 32. In addition, the maximum number of all counters in all devices is 1024 (for example, 64 devices with 16 counters each).
     */
    @org.jetbrains.annotations.NotNull java.util.Map<java.lang.String, imports.k8s.CounterV1Alpha3> getCounters();

    /**
     * CounterSet defines the set from which the counters defined will be consumed.
     */
    @org.jetbrains.annotations.NotNull java.lang.String getCounterSet();

    /**
     * @return a {@link Builder} of {@link DeviceCounterConsumptionV1Alpha3}
     */
    static Builder builder() {
        return new Builder();
    }
    /**
     * A builder for {@link DeviceCounterConsumptionV1Alpha3}
     */
    public static final class Builder implements software.amazon.jsii.Builder<DeviceCounterConsumptionV1Alpha3> {
        java.util.Map<java.lang.String, imports.k8s.CounterV1Alpha3> counters;
        java.lang.String counterSet;

        /**
         * Sets the value of {@link DeviceCounterConsumptionV1Alpha3#getCounters}
         * @param counters Counters defines the Counter that will be consumed by the device. This parameter is required.
         *                 The maximum number counters in a device is 32. In addition, the maximum number of all counters in all devices is 1024 (for example, 64 devices with 16 counters each).
         * @return {@code this}
         */
        @SuppressWarnings("unchecked")
        public Builder counters(java.util.Map<java.lang.String, ? extends imports.k8s.CounterV1Alpha3> counters) {
            this.counters = (java.util.Map<java.lang.String, imports.k8s.CounterV1Alpha3>)counters;
            return this;
        }

        /**
         * Sets the value of {@link DeviceCounterConsumptionV1Alpha3#getCounterSet}
         * @param counterSet CounterSet defines the set from which the counters defined will be consumed. This parameter is required.
         * @return {@code this}
         */
        public Builder counterSet(java.lang.String counterSet) {
            this.counterSet = counterSet;
            return this;
        }

        /**
         * Builds the configured instance.
         * @return a new instance of {@link DeviceCounterConsumptionV1Alpha3}
         * @throws NullPointerException if any required attribute was not provided
         */
        @Override
        public DeviceCounterConsumptionV1Alpha3 build() {
            return new Jsii$Proxy(this);
        }
    }

    /**
     * An implementation for {@link DeviceCounterConsumptionV1Alpha3}
     */
    @software.amazon.jsii.Internal
    final class Jsii$Proxy extends software.amazon.jsii.JsiiObject implements DeviceCounterConsumptionV1Alpha3 {
        private final java.util.Map<java.lang.String, imports.k8s.CounterV1Alpha3> counters;
        private final java.lang.String counterSet;

        /**
         * Constructor that initializes the object based on values retrieved from the JsiiObject.
         * @param objRef Reference to the JSII managed object.
         */
        protected Jsii$Proxy(final software.amazon.jsii.JsiiObjectRef objRef) {
            super(objRef);
            this.counters = software.amazon.jsii.Kernel.get(this, "counters", software.amazon.jsii.NativeType.mapOf(software.amazon.jsii.NativeType.forClass(imports.k8s.CounterV1Alpha3.class)));
            this.counterSet = software.amazon.jsii.Kernel.get(this, "counterSet", software.amazon.jsii.NativeType.forClass(java.lang.String.class));
        }

        /**
         * Constructor that initializes the object based on literal property values passed by the {@link Builder}.
         */
        @SuppressWarnings("unchecked")
        protected Jsii$Proxy(final Builder builder) {
            super(software.amazon.jsii.JsiiObject.InitializationMode.JSII);
            this.counters = (java.util.Map<java.lang.String, imports.k8s.CounterV1Alpha3>)java.util.Objects.requireNonNull(builder.counters, "counters is required");
            this.counterSet = java.util.Objects.requireNonNull(builder.counterSet, "counterSet is required");
        }

        @Override
        public final java.util.Map<java.lang.String, imports.k8s.CounterV1Alpha3> getCounters() {
            return this.counters;
        }

        @Override
        public final java.lang.String getCounterSet() {
            return this.counterSet;
        }

        @Override
        @software.amazon.jsii.Internal
        public com.fasterxml.jackson.databind.JsonNode $jsii$toJson() {
            final com.fasterxml.jackson.databind.ObjectMapper om = software.amazon.jsii.JsiiObjectMapper.INSTANCE;
            final com.fasterxml.jackson.databind.node.ObjectNode data = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();

            data.set("counters", om.valueToTree(this.getCounters()));
            data.set("counterSet", om.valueToTree(this.getCounterSet()));

            final com.fasterxml.jackson.databind.node.ObjectNode struct = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            struct.set("fqn", om.valueToTree("k8s.DeviceCounterConsumptionV1Alpha3"));
            struct.set("data", data);

            final com.fasterxml.jackson.databind.node.ObjectNode obj = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            obj.set("$jsii.struct", struct);

            return obj;
        }

        @Override
        public final boolean equals(final java.lang.Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;

            DeviceCounterConsumptionV1Alpha3.Jsii$Proxy that = (DeviceCounterConsumptionV1Alpha3.Jsii$Proxy) o;

            if (!counters.equals(that.counters)) return false;
            return this.counterSet.equals(that.counterSet);
        }

        @Override
        public final int hashCode() {
            int result = this.counters.hashCode();
            result = 31 * result + (this.counterSet.hashCode());
            return result;
        }
    }
}
