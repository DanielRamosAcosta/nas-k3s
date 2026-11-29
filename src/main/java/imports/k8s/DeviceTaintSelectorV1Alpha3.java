package imports.k8s;

/**
 * DeviceTaintSelector defines which device(s) a DeviceTaintRule applies to.
 * <p>
 * The empty selector matches all devices. Without a selector, no devices are matched.
 */
@javax.annotation.Generated(value = "jsii-pacmak/1.143.0 (build bc8772e)", date = "2026-11-29T12:54:12.979Z")
@software.amazon.jsii.Jsii(module = imports.k8s.$Module.class, fqn = "k8s.DeviceTaintSelectorV1Alpha3")
@software.amazon.jsii.Jsii.Proxy(DeviceTaintSelectorV1Alpha3.Jsii$Proxy.class)
public interface DeviceTaintSelectorV1Alpha3 extends software.amazon.jsii.JsiiSerializable {

    /**
     * If device is set, only devices with that name are selected. This field corresponds to slice.spec.devices[].name.
     * <p>
     * Setting also driver and pool may be required to avoid ambiguity, but is not required.
     */
    default @org.jetbrains.annotations.Nullable java.lang.String getDevice() {
        return null;
    }

    /**
     * If DeviceClassName is set, the selectors defined there must be satisfied by a device to be selected.
     * <p>
     * This field corresponds to class.metadata.name.
     */
    default @org.jetbrains.annotations.Nullable java.lang.String getDeviceClassName() {
        return null;
    }

    /**
     * If driver is set, only devices from that driver are selected.
     * <p>
     * This fields corresponds to slice.spec.driver.
     */
    default @org.jetbrains.annotations.Nullable java.lang.String getDriver() {
        return null;
    }

    /**
     * If pool is set, only devices in that pool are selected.
     * <p>
     * Also setting the driver name may be useful to avoid ambiguity when different drivers use the same pool name, but this is not required because selecting pools from different drivers may also be useful, for example when drivers with node-local devices use the node name as their pool name.
     */
    default @org.jetbrains.annotations.Nullable java.lang.String getPool() {
        return null;
    }

    /**
     * Selectors contains the same selection criteria as a ResourceClaim.
     * <p>
     * Currently, CEL expressions are supported. All of these selectors must be satisfied.
     */
    default @org.jetbrains.annotations.Nullable java.util.List<imports.k8s.DeviceSelectorV1Alpha3> getSelectors() {
        return null;
    }

    /**
     * @return a {@link Builder} of {@link DeviceTaintSelectorV1Alpha3}
     */
    static Builder builder() {
        return new Builder();
    }
    /**
     * A builder for {@link DeviceTaintSelectorV1Alpha3}
     */
    public static final class Builder implements software.amazon.jsii.Builder<DeviceTaintSelectorV1Alpha3> {
        java.lang.String device;
        java.lang.String deviceClassName;
        java.lang.String driver;
        java.lang.String pool;
        java.util.List<imports.k8s.DeviceSelectorV1Alpha3> selectors;

        /**
         * Sets the value of {@link DeviceTaintSelectorV1Alpha3#getDevice}
         * @param device If device is set, only devices with that name are selected. This field corresponds to slice.spec.devices[].name.
         *               Setting also driver and pool may be required to avoid ambiguity, but is not required.
         * @return {@code this}
         */
        public Builder device(java.lang.String device) {
            this.device = device;
            return this;
        }

        /**
         * Sets the value of {@link DeviceTaintSelectorV1Alpha3#getDeviceClassName}
         * @param deviceClassName If DeviceClassName is set, the selectors defined there must be satisfied by a device to be selected.
         *                        This field corresponds to class.metadata.name.
         * @return {@code this}
         */
        public Builder deviceClassName(java.lang.String deviceClassName) {
            this.deviceClassName = deviceClassName;
            return this;
        }

        /**
         * Sets the value of {@link DeviceTaintSelectorV1Alpha3#getDriver}
         * @param driver If driver is set, only devices from that driver are selected.
         *               This fields corresponds to slice.spec.driver.
         * @return {@code this}
         */
        public Builder driver(java.lang.String driver) {
            this.driver = driver;
            return this;
        }

        /**
         * Sets the value of {@link DeviceTaintSelectorV1Alpha3#getPool}
         * @param pool If pool is set, only devices in that pool are selected.
         *             Also setting the driver name may be useful to avoid ambiguity when different drivers use the same pool name, but this is not required because selecting pools from different drivers may also be useful, for example when drivers with node-local devices use the node name as their pool name.
         * @return {@code this}
         */
        public Builder pool(java.lang.String pool) {
            this.pool = pool;
            return this;
        }

        /**
         * Sets the value of {@link DeviceTaintSelectorV1Alpha3#getSelectors}
         * @param selectors Selectors contains the same selection criteria as a ResourceClaim.
         *                  Currently, CEL expressions are supported. All of these selectors must be satisfied.
         * @return {@code this}
         */
        @SuppressWarnings("unchecked")
        public Builder selectors(java.util.List<? extends imports.k8s.DeviceSelectorV1Alpha3> selectors) {
            this.selectors = (java.util.List<imports.k8s.DeviceSelectorV1Alpha3>)selectors;
            return this;
        }

        /**
         * Builds the configured instance.
         * @return a new instance of {@link DeviceTaintSelectorV1Alpha3}
         * @throws NullPointerException if any required attribute was not provided
         */
        @Override
        public DeviceTaintSelectorV1Alpha3 build() {
            return new Jsii$Proxy(this);
        }
    }

    /**
     * An implementation for {@link DeviceTaintSelectorV1Alpha3}
     */
    @software.amazon.jsii.Internal
    final class Jsii$Proxy extends software.amazon.jsii.JsiiObject implements DeviceTaintSelectorV1Alpha3 {
        private final java.lang.String device;
        private final java.lang.String deviceClassName;
        private final java.lang.String driver;
        private final java.lang.String pool;
        private final java.util.List<imports.k8s.DeviceSelectorV1Alpha3> selectors;

        /**
         * Constructor that initializes the object based on values retrieved from the JsiiObject.
         * @param objRef Reference to the JSII managed object.
         */
        protected Jsii$Proxy(final software.amazon.jsii.JsiiObjectRef objRef) {
            super(objRef);
            this.device = software.amazon.jsii.Kernel.get(this, "device", software.amazon.jsii.NativeType.forClass(java.lang.String.class));
            this.deviceClassName = software.amazon.jsii.Kernel.get(this, "deviceClassName", software.amazon.jsii.NativeType.forClass(java.lang.String.class));
            this.driver = software.amazon.jsii.Kernel.get(this, "driver", software.amazon.jsii.NativeType.forClass(java.lang.String.class));
            this.pool = software.amazon.jsii.Kernel.get(this, "pool", software.amazon.jsii.NativeType.forClass(java.lang.String.class));
            this.selectors = software.amazon.jsii.Kernel.get(this, "selectors", software.amazon.jsii.NativeType.listOf(software.amazon.jsii.NativeType.forClass(imports.k8s.DeviceSelectorV1Alpha3.class)));
        }

        /**
         * Constructor that initializes the object based on literal property values passed by the {@link Builder}.
         */
        @SuppressWarnings("unchecked")
        protected Jsii$Proxy(final Builder builder) {
            super(software.amazon.jsii.JsiiObject.InitializationMode.JSII);
            this.device = builder.device;
            this.deviceClassName = builder.deviceClassName;
            this.driver = builder.driver;
            this.pool = builder.pool;
            this.selectors = (java.util.List<imports.k8s.DeviceSelectorV1Alpha3>)builder.selectors;
        }

        @Override
        public final java.lang.String getDevice() {
            return this.device;
        }

        @Override
        public final java.lang.String getDeviceClassName() {
            return this.deviceClassName;
        }

        @Override
        public final java.lang.String getDriver() {
            return this.driver;
        }

        @Override
        public final java.lang.String getPool() {
            return this.pool;
        }

        @Override
        public final java.util.List<imports.k8s.DeviceSelectorV1Alpha3> getSelectors() {
            return this.selectors;
        }

        @Override
        @software.amazon.jsii.Internal
        public com.fasterxml.jackson.databind.JsonNode $jsii$toJson() {
            final com.fasterxml.jackson.databind.ObjectMapper om = software.amazon.jsii.JsiiObjectMapper.INSTANCE;
            final com.fasterxml.jackson.databind.node.ObjectNode data = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();

            if (this.getDevice() != null) {
                data.set("device", om.valueToTree(this.getDevice()));
            }
            if (this.getDeviceClassName() != null) {
                data.set("deviceClassName", om.valueToTree(this.getDeviceClassName()));
            }
            if (this.getDriver() != null) {
                data.set("driver", om.valueToTree(this.getDriver()));
            }
            if (this.getPool() != null) {
                data.set("pool", om.valueToTree(this.getPool()));
            }
            if (this.getSelectors() != null) {
                data.set("selectors", om.valueToTree(this.getSelectors()));
            }

            final com.fasterxml.jackson.databind.node.ObjectNode struct = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            struct.set("fqn", om.valueToTree("k8s.DeviceTaintSelectorV1Alpha3"));
            struct.set("data", data);

            final com.fasterxml.jackson.databind.node.ObjectNode obj = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            obj.set("$jsii.struct", struct);

            return obj;
        }

        @Override
        public final boolean equals(final java.lang.Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;

            DeviceTaintSelectorV1Alpha3.Jsii$Proxy that = (DeviceTaintSelectorV1Alpha3.Jsii$Proxy) o;

            if (this.device != null ? !this.device.equals(that.device) : that.device != null) return false;
            if (this.deviceClassName != null ? !this.deviceClassName.equals(that.deviceClassName) : that.deviceClassName != null) return false;
            if (this.driver != null ? !this.driver.equals(that.driver) : that.driver != null) return false;
            if (this.pool != null ? !this.pool.equals(that.pool) : that.pool != null) return false;
            return this.selectors != null ? this.selectors.equals(that.selectors) : that.selectors == null;
        }

        @Override
        public final int hashCode() {
            int result = this.device != null ? this.device.hashCode() : 0;
            result = 31 * result + (this.deviceClassName != null ? this.deviceClassName.hashCode() : 0);
            result = 31 * result + (this.driver != null ? this.driver.hashCode() : 0);
            result = 31 * result + (this.pool != null ? this.pool.hashCode() : 0);
            result = 31 * result + (this.selectors != null ? this.selectors.hashCode() : 0);
            return result;
        }
    }
}
