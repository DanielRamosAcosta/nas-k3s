package imports.k8s;

/**
 * CounterSet defines a named set of counters that are available to be used by devices defined in the ResourceSlice.
 * <p>
 * The counters are not allocatable by themselves, but can be referenced by devices. When a device is allocated, the portion of counters it uses will no longer be available for use by other devices.
 */
@javax.annotation.Generated(value = "jsii-pacmak/1.143.0 (build bc8772e)", date = "2026-11-29T12:54:12.965Z")
@software.amazon.jsii.Jsii(module = imports.k8s.$Module.class, fqn = "k8s.CounterSetV1Alpha3")
@software.amazon.jsii.Jsii.Proxy(CounterSetV1Alpha3.Jsii$Proxy.class)
public interface CounterSetV1Alpha3 extends software.amazon.jsii.JsiiSerializable {

    /**
     * Counters defines the counters that will be consumed by the device.
     * <p>
     * The name of each counter must be unique in that set and must be a DNS label.
     * <p>
     * To ensure this uniqueness, capacities defined by the vendor must be listed without the driver name as domain prefix in their name. All others must be listed with their domain prefix.
     * <p>
     * The maximum number of counters is 32.
     */
    @org.jetbrains.annotations.NotNull java.util.Map<java.lang.String, imports.k8s.CounterV1Alpha3> getCounters();

    /**
     * CounterSet is the name of the set from which the counters defined will be consumed.
     */
    @org.jetbrains.annotations.NotNull java.lang.String getName();

    /**
     * @return a {@link Builder} of {@link CounterSetV1Alpha3}
     */
    static Builder builder() {
        return new Builder();
    }
    /**
     * A builder for {@link CounterSetV1Alpha3}
     */
    public static final class Builder implements software.amazon.jsii.Builder<CounterSetV1Alpha3> {
        java.util.Map<java.lang.String, imports.k8s.CounterV1Alpha3> counters;
        java.lang.String name;

        /**
         * Sets the value of {@link CounterSetV1Alpha3#getCounters}
         * @param counters Counters defines the counters that will be consumed by the device. This parameter is required.
         *                 The name of each counter must be unique in that set and must be a DNS label.
         *                 <p>
         *                 To ensure this uniqueness, capacities defined by the vendor must be listed without the driver name as domain prefix in their name. All others must be listed with their domain prefix.
         *                 <p>
         *                 The maximum number of counters is 32.
         * @return {@code this}
         */
        @SuppressWarnings("unchecked")
        public Builder counters(java.util.Map<java.lang.String, ? extends imports.k8s.CounterV1Alpha3> counters) {
            this.counters = (java.util.Map<java.lang.String, imports.k8s.CounterV1Alpha3>)counters;
            return this;
        }

        /**
         * Sets the value of {@link CounterSetV1Alpha3#getName}
         * @param name CounterSet is the name of the set from which the counters defined will be consumed. This parameter is required.
         * @return {@code this}
         */
        public Builder name(java.lang.String name) {
            this.name = name;
            return this;
        }

        /**
         * Builds the configured instance.
         * @return a new instance of {@link CounterSetV1Alpha3}
         * @throws NullPointerException if any required attribute was not provided
         */
        @Override
        public CounterSetV1Alpha3 build() {
            return new Jsii$Proxy(this);
        }
    }

    /**
     * An implementation for {@link CounterSetV1Alpha3}
     */
    @software.amazon.jsii.Internal
    final class Jsii$Proxy extends software.amazon.jsii.JsiiObject implements CounterSetV1Alpha3 {
        private final java.util.Map<java.lang.String, imports.k8s.CounterV1Alpha3> counters;
        private final java.lang.String name;

        /**
         * Constructor that initializes the object based on values retrieved from the JsiiObject.
         * @param objRef Reference to the JSII managed object.
         */
        protected Jsii$Proxy(final software.amazon.jsii.JsiiObjectRef objRef) {
            super(objRef);
            this.counters = software.amazon.jsii.Kernel.get(this, "counters", software.amazon.jsii.NativeType.mapOf(software.amazon.jsii.NativeType.forClass(imports.k8s.CounterV1Alpha3.class)));
            this.name = software.amazon.jsii.Kernel.get(this, "name", software.amazon.jsii.NativeType.forClass(java.lang.String.class));
        }

        /**
         * Constructor that initializes the object based on literal property values passed by the {@link Builder}.
         */
        @SuppressWarnings("unchecked")
        protected Jsii$Proxy(final Builder builder) {
            super(software.amazon.jsii.JsiiObject.InitializationMode.JSII);
            this.counters = (java.util.Map<java.lang.String, imports.k8s.CounterV1Alpha3>)java.util.Objects.requireNonNull(builder.counters, "counters is required");
            this.name = java.util.Objects.requireNonNull(builder.name, "name is required");
        }

        @Override
        public final java.util.Map<java.lang.String, imports.k8s.CounterV1Alpha3> getCounters() {
            return this.counters;
        }

        @Override
        public final java.lang.String getName() {
            return this.name;
        }

        @Override
        @software.amazon.jsii.Internal
        public com.fasterxml.jackson.databind.JsonNode $jsii$toJson() {
            final com.fasterxml.jackson.databind.ObjectMapper om = software.amazon.jsii.JsiiObjectMapper.INSTANCE;
            final com.fasterxml.jackson.databind.node.ObjectNode data = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();

            data.set("counters", om.valueToTree(this.getCounters()));
            data.set("name", om.valueToTree(this.getName()));

            final com.fasterxml.jackson.databind.node.ObjectNode struct = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            struct.set("fqn", om.valueToTree("k8s.CounterSetV1Alpha3"));
            struct.set("data", data);

            final com.fasterxml.jackson.databind.node.ObjectNode obj = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            obj.set("$jsii.struct", struct);

            return obj;
        }

        @Override
        public final boolean equals(final java.lang.Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;

            CounterSetV1Alpha3.Jsii$Proxy that = (CounterSetV1Alpha3.Jsii$Proxy) o;

            if (!counters.equals(that.counters)) return false;
            return this.name.equals(that.name);
        }

        @Override
        public final int hashCode() {
            int result = this.counters.hashCode();
            result = 31 * result + (this.name.hashCode());
            return result;
        }
    }
}
