package imports.k8s;

/**
 * DeviceRequest is a request for devices required for a claim.
 * <p>
 * This is typically a request for a single resource like a device, but can also ask for several identical devices. With FirstAvailable it is also possible to provide a prioritized list of requests.
 */
@javax.annotation.Generated(value = "jsii-pacmak/1.143.0 (build bc8772e)", date = "2026-11-29T12:54:12.977Z")
@software.amazon.jsii.Jsii(module = imports.k8s.$Module.class, fqn = "k8s.DeviceRequestV1Beta2")
@software.amazon.jsii.Jsii.Proxy(DeviceRequestV1Beta2.Jsii$Proxy.class)
public interface DeviceRequestV1Beta2 extends software.amazon.jsii.JsiiSerializable {

    /**
     * Name can be used to reference this request in a pod.spec.containers[].resources.claims entry and in a constraint of the claim.
     * <p>
     * References using the name in the DeviceRequest will uniquely identify a request when the Exactly field is set. When the FirstAvailable field is set, a reference to the name of the DeviceRequest will match whatever subrequest is chosen by the scheduler.
     * <p>
     * Must be a DNS label.
     */
    @org.jetbrains.annotations.NotNull java.lang.String getName();

    /**
     * Exactly specifies the details for a single request that must be met exactly for the request to be satisfied.
     * <p>
     * One of Exactly or FirstAvailable must be set.
     */
    default @org.jetbrains.annotations.Nullable imports.k8s.ExactDeviceRequestV1Beta2 getExactly() {
        return null;
    }

    /**
     * FirstAvailable contains subrequests, of which exactly one will be selected by the scheduler.
     * <p>
     * It tries to satisfy them in the order in which they are listed here. So if there are two entries in the list, the scheduler will only check the second one if it determines that the first one can not be used.
     * <p>
     * DRA does not yet implement scoring, so the scheduler will select the first set of devices that satisfies all the requests in the claim. And if the requirements can be satisfied on more than one node, other scheduling features will determine which node is chosen. This means that the set of devices allocated to a claim might not be the optimal set available to the cluster. Scoring will be implemented later.
     */
    default @org.jetbrains.annotations.Nullable java.util.List<imports.k8s.DeviceSubRequestV1Beta2> getFirstAvailable() {
        return null;
    }

    /**
     * @return a {@link Builder} of {@link DeviceRequestV1Beta2}
     */
    static Builder builder() {
        return new Builder();
    }
    /**
     * A builder for {@link DeviceRequestV1Beta2}
     */
    public static final class Builder implements software.amazon.jsii.Builder<DeviceRequestV1Beta2> {
        java.lang.String name;
        imports.k8s.ExactDeviceRequestV1Beta2 exactly;
        java.util.List<imports.k8s.DeviceSubRequestV1Beta2> firstAvailable;

        /**
         * Sets the value of {@link DeviceRequestV1Beta2#getName}
         * @param name Name can be used to reference this request in a pod.spec.containers[].resources.claims entry and in a constraint of the claim. This parameter is required.
         *             References using the name in the DeviceRequest will uniquely identify a request when the Exactly field is set. When the FirstAvailable field is set, a reference to the name of the DeviceRequest will match whatever subrequest is chosen by the scheduler.
         *             <p>
         *             Must be a DNS label.
         * @return {@code this}
         */
        public Builder name(java.lang.String name) {
            this.name = name;
            return this;
        }

        /**
         * Sets the value of {@link DeviceRequestV1Beta2#getExactly}
         * @param exactly Exactly specifies the details for a single request that must be met exactly for the request to be satisfied.
         *                One of Exactly or FirstAvailable must be set.
         * @return {@code this}
         */
        public Builder exactly(imports.k8s.ExactDeviceRequestV1Beta2 exactly) {
            this.exactly = exactly;
            return this;
        }

        /**
         * Sets the value of {@link DeviceRequestV1Beta2#getFirstAvailable}
         * @param firstAvailable FirstAvailable contains subrequests, of which exactly one will be selected by the scheduler.
         *                       It tries to satisfy them in the order in which they are listed here. So if there are two entries in the list, the scheduler will only check the second one if it determines that the first one can not be used.
         *                       <p>
         *                       DRA does not yet implement scoring, so the scheduler will select the first set of devices that satisfies all the requests in the claim. And if the requirements can be satisfied on more than one node, other scheduling features will determine which node is chosen. This means that the set of devices allocated to a claim might not be the optimal set available to the cluster. Scoring will be implemented later.
         * @return {@code this}
         */
        @SuppressWarnings("unchecked")
        public Builder firstAvailable(java.util.List<? extends imports.k8s.DeviceSubRequestV1Beta2> firstAvailable) {
            this.firstAvailable = (java.util.List<imports.k8s.DeviceSubRequestV1Beta2>)firstAvailable;
            return this;
        }

        /**
         * Builds the configured instance.
         * @return a new instance of {@link DeviceRequestV1Beta2}
         * @throws NullPointerException if any required attribute was not provided
         */
        @Override
        public DeviceRequestV1Beta2 build() {
            return new Jsii$Proxy(this);
        }
    }

    /**
     * An implementation for {@link DeviceRequestV1Beta2}
     */
    @software.amazon.jsii.Internal
    final class Jsii$Proxy extends software.amazon.jsii.JsiiObject implements DeviceRequestV1Beta2 {
        private final java.lang.String name;
        private final imports.k8s.ExactDeviceRequestV1Beta2 exactly;
        private final java.util.List<imports.k8s.DeviceSubRequestV1Beta2> firstAvailable;

        /**
         * Constructor that initializes the object based on values retrieved from the JsiiObject.
         * @param objRef Reference to the JSII managed object.
         */
        protected Jsii$Proxy(final software.amazon.jsii.JsiiObjectRef objRef) {
            super(objRef);
            this.name = software.amazon.jsii.Kernel.get(this, "name", software.amazon.jsii.NativeType.forClass(java.lang.String.class));
            this.exactly = software.amazon.jsii.Kernel.get(this, "exactly", software.amazon.jsii.NativeType.forClass(imports.k8s.ExactDeviceRequestV1Beta2.class));
            this.firstAvailable = software.amazon.jsii.Kernel.get(this, "firstAvailable", software.amazon.jsii.NativeType.listOf(software.amazon.jsii.NativeType.forClass(imports.k8s.DeviceSubRequestV1Beta2.class)));
        }

        /**
         * Constructor that initializes the object based on literal property values passed by the {@link Builder}.
         */
        @SuppressWarnings("unchecked")
        protected Jsii$Proxy(final Builder builder) {
            super(software.amazon.jsii.JsiiObject.InitializationMode.JSII);
            this.name = java.util.Objects.requireNonNull(builder.name, "name is required");
            this.exactly = builder.exactly;
            this.firstAvailable = (java.util.List<imports.k8s.DeviceSubRequestV1Beta2>)builder.firstAvailable;
        }

        @Override
        public final java.lang.String getName() {
            return this.name;
        }

        @Override
        public final imports.k8s.ExactDeviceRequestV1Beta2 getExactly() {
            return this.exactly;
        }

        @Override
        public final java.util.List<imports.k8s.DeviceSubRequestV1Beta2> getFirstAvailable() {
            return this.firstAvailable;
        }

        @Override
        @software.amazon.jsii.Internal
        public com.fasterxml.jackson.databind.JsonNode $jsii$toJson() {
            final com.fasterxml.jackson.databind.ObjectMapper om = software.amazon.jsii.JsiiObjectMapper.INSTANCE;
            final com.fasterxml.jackson.databind.node.ObjectNode data = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();

            data.set("name", om.valueToTree(this.getName()));
            if (this.getExactly() != null) {
                data.set("exactly", om.valueToTree(this.getExactly()));
            }
            if (this.getFirstAvailable() != null) {
                data.set("firstAvailable", om.valueToTree(this.getFirstAvailable()));
            }

            final com.fasterxml.jackson.databind.node.ObjectNode struct = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            struct.set("fqn", om.valueToTree("k8s.DeviceRequestV1Beta2"));
            struct.set("data", data);

            final com.fasterxml.jackson.databind.node.ObjectNode obj = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            obj.set("$jsii.struct", struct);

            return obj;
        }

        @Override
        public final boolean equals(final java.lang.Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;

            DeviceRequestV1Beta2.Jsii$Proxy that = (DeviceRequestV1Beta2.Jsii$Proxy) o;

            if (!name.equals(that.name)) return false;
            if (this.exactly != null ? !this.exactly.equals(that.exactly) : that.exactly != null) return false;
            return this.firstAvailable != null ? this.firstAvailable.equals(that.firstAvailable) : that.firstAvailable == null;
        }

        @Override
        public final int hashCode() {
            int result = this.name.hashCode();
            result = 31 * result + (this.exactly != null ? this.exactly.hashCode() : 0);
            result = 31 * result + (this.firstAvailable != null ? this.firstAvailable.hashCode() : 0);
            return result;
        }
    }
}
