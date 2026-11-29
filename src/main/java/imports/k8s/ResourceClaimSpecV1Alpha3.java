package imports.k8s;

/**
 * ResourceClaimSpec defines what is being requested in a ResourceClaim and how to configure it.
 */
@javax.annotation.Generated(value = "jsii-pacmak/1.143.0 (build bc8772e)", date = "2026-11-29T12:54:13.072Z")
@software.amazon.jsii.Jsii(module = imports.k8s.$Module.class, fqn = "k8s.ResourceClaimSpecV1Alpha3")
@software.amazon.jsii.Jsii.Proxy(ResourceClaimSpecV1Alpha3.Jsii$Proxy.class)
public interface ResourceClaimSpecV1Alpha3 extends software.amazon.jsii.JsiiSerializable {

    /**
     * Devices defines how to request devices.
     */
    default @org.jetbrains.annotations.Nullable imports.k8s.DeviceClaimV1Alpha3 getDevices() {
        return null;
    }

    /**
     * @return a {@link Builder} of {@link ResourceClaimSpecV1Alpha3}
     */
    static Builder builder() {
        return new Builder();
    }
    /**
     * A builder for {@link ResourceClaimSpecV1Alpha3}
     */
    public static final class Builder implements software.amazon.jsii.Builder<ResourceClaimSpecV1Alpha3> {
        imports.k8s.DeviceClaimV1Alpha3 devices;

        /**
         * Sets the value of {@link ResourceClaimSpecV1Alpha3#getDevices}
         * @param devices Devices defines how to request devices.
         * @return {@code this}
         */
        public Builder devices(imports.k8s.DeviceClaimV1Alpha3 devices) {
            this.devices = devices;
            return this;
        }

        /**
         * Builds the configured instance.
         * @return a new instance of {@link ResourceClaimSpecV1Alpha3}
         * @throws NullPointerException if any required attribute was not provided
         */
        @Override
        public ResourceClaimSpecV1Alpha3 build() {
            return new Jsii$Proxy(this);
        }
    }

    /**
     * An implementation for {@link ResourceClaimSpecV1Alpha3}
     */
    @software.amazon.jsii.Internal
    final class Jsii$Proxy extends software.amazon.jsii.JsiiObject implements ResourceClaimSpecV1Alpha3 {
        private final imports.k8s.DeviceClaimV1Alpha3 devices;

        /**
         * Constructor that initializes the object based on values retrieved from the JsiiObject.
         * @param objRef Reference to the JSII managed object.
         */
        protected Jsii$Proxy(final software.amazon.jsii.JsiiObjectRef objRef) {
            super(objRef);
            this.devices = software.amazon.jsii.Kernel.get(this, "devices", software.amazon.jsii.NativeType.forClass(imports.k8s.DeviceClaimV1Alpha3.class));
        }

        /**
         * Constructor that initializes the object based on literal property values passed by the {@link Builder}.
         */
        protected Jsii$Proxy(final Builder builder) {
            super(software.amazon.jsii.JsiiObject.InitializationMode.JSII);
            this.devices = builder.devices;
        }

        @Override
        public final imports.k8s.DeviceClaimV1Alpha3 getDevices() {
            return this.devices;
        }

        @Override
        @software.amazon.jsii.Internal
        public com.fasterxml.jackson.databind.JsonNode $jsii$toJson() {
            final com.fasterxml.jackson.databind.ObjectMapper om = software.amazon.jsii.JsiiObjectMapper.INSTANCE;
            final com.fasterxml.jackson.databind.node.ObjectNode data = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();

            if (this.getDevices() != null) {
                data.set("devices", om.valueToTree(this.getDevices()));
            }

            final com.fasterxml.jackson.databind.node.ObjectNode struct = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            struct.set("fqn", om.valueToTree("k8s.ResourceClaimSpecV1Alpha3"));
            struct.set("data", data);

            final com.fasterxml.jackson.databind.node.ObjectNode obj = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            obj.set("$jsii.struct", struct);

            return obj;
        }

        @Override
        public final boolean equals(final java.lang.Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;

            ResourceClaimSpecV1Alpha3.Jsii$Proxy that = (ResourceClaimSpecV1Alpha3.Jsii$Proxy) o;

            return this.devices != null ? this.devices.equals(that.devices) : that.devices == null;
        }

        @Override
        public final int hashCode() {
            int result = this.devices != null ? this.devices.hashCode() : 0;
            return result;
        }
    }
}
