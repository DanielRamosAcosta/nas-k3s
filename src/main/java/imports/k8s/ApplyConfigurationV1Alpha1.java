package imports.k8s;

/**
 * ApplyConfiguration defines the desired configuration values of an object.
 */
@javax.annotation.Generated(value = "jsii-pacmak/1.143.0 (build bc8772e)", date = "2026-11-29T12:54:12.950Z")
@software.amazon.jsii.Jsii(module = imports.k8s.$Module.class, fqn = "k8s.ApplyConfigurationV1Alpha1")
@software.amazon.jsii.Jsii.Proxy(ApplyConfigurationV1Alpha1.Jsii$Proxy.class)
public interface ApplyConfigurationV1Alpha1 extends software.amazon.jsii.JsiiSerializable {

    /**
     * expression will be evaluated by CEL to create an apply configuration. ref: https://github.com/google/cel-spec.
     * <p>
     * Apply configurations are declared in CEL using object initialization. For example, this CEL expression returns an apply configuration to set a single field:
     * <p>
     * Object{
     * spec: Object.spec{
     * serviceAccountName: "example"
     * }
     * }
     * <p>
     * Apply configurations may not modify atomic structs, maps or arrays due to the risk of accidental deletion of values not included in the apply configuration.
     * <p>
     * CEL expressions have access to the object types needed to create apply configurations:
     * <p>
     * <ul>
     * <li>'Object' - CEL type of the resource object. - 'Object.<fieldName>' - CEL type of object field (such as 'Object.spec') - 'Object.<fieldName1>.<fieldName2>...<fieldNameN>` - CEL type of nested field (such as 'Object.spec.containers')</li>
     * </ul>
     * <p>
     * CEL expressions have access to the contents of the API request, organized into CEL variables as well as some other useful variables:
     * <p>
     * <ul>
     * <li>'object' - The object from the incoming request. The value is null for DELETE requests. - 'oldObject' - The existing object. The value is null for CREATE requests. - 'request' - Attributes of the API request(<a href="/pkg/apis/admission/types.go#AdmissionRequest">ref</a>). - 'params' - Parameter resource referred to by the policy binding being evaluated. Only populated if the policy has a ParamKind. - 'namespaceObject' - The namespace object that the incoming object belongs to. The value is null for cluster-scoped resources. - 'variables' - Map of composited variables, from its name to its lazily evaluated value.
     * For example, a variable named 'foo' can be accessed as 'variables.foo'.</li>
     * <li>'authorizer' - A CEL Authorizer. May be used to perform authorization checks for the principal (user or service account) of the request.
     * See https://pkg.go.dev/k8s.io/apiserver/pkg/cel/library#Authz</li>
     * <li>'authorizer.requestResource' - A CEL ResourceCheck constructed from the 'authorizer' and configured with the
     * request resource.</li>
     * </ul>
     * <p>
     * The <code>apiVersion</code>, <code>kind</code>, <code>metadata.name</code> and <code>metadata.generateName</code> are always accessible from the root of the object. No other metadata properties are accessible.
     * <p>
     * Only property names of the form <code>[a-zA-Z_.-/][a-zA-Z0-9_.-/]*</code> are accessible. Required.
     */
    default @org.jetbrains.annotations.Nullable java.lang.String getExpression() {
        return null;
    }

    /**
     * @return a {@link Builder} of {@link ApplyConfigurationV1Alpha1}
     */
    static Builder builder() {
        return new Builder();
    }
    /**
     * A builder for {@link ApplyConfigurationV1Alpha1}
     */
    public static final class Builder implements software.amazon.jsii.Builder<ApplyConfigurationV1Alpha1> {
        java.lang.String expression;

        /**
         * Sets the value of {@link ApplyConfigurationV1Alpha1#getExpression}
         * @param expression expression will be evaluated by CEL to create an apply configuration. ref: https://github.com/google/cel-spec.
         *                   Apply configurations are declared in CEL using object initialization. For example, this CEL expression returns an apply configuration to set a single field:
         *                   <p>
         *                   Object{
         *                   spec: Object.spec{
         *                   serviceAccountName: "example"
         *                   }
         *                   }
         *                   <p>
         *                   Apply configurations may not modify atomic structs, maps or arrays due to the risk of accidental deletion of values not included in the apply configuration.
         *                   <p>
         *                   CEL expressions have access to the object types needed to create apply configurations:
         *                   <p>
         *                   <ul>
         *                   <li>'Object' - CEL type of the resource object. - 'Object.<fieldName>' - CEL type of object field (such as 'Object.spec') - 'Object.<fieldName1>.<fieldName2>...<fieldNameN>` - CEL type of nested field (such as 'Object.spec.containers')</li>
         *                   </ul>
         *                   <p>
         *                   CEL expressions have access to the contents of the API request, organized into CEL variables as well as some other useful variables:
         *                   <p>
         *                   <ul>
         *                   <li>'object' - The object from the incoming request. The value is null for DELETE requests. - 'oldObject' - The existing object. The value is null for CREATE requests. - 'request' - Attributes of the API request(<a href="/pkg/apis/admission/types.go#AdmissionRequest">ref</a>). - 'params' - Parameter resource referred to by the policy binding being evaluated. Only populated if the policy has a ParamKind. - 'namespaceObject' - The namespace object that the incoming object belongs to. The value is null for cluster-scoped resources. - 'variables' - Map of composited variables, from its name to its lazily evaluated value.
         *                   For example, a variable named 'foo' can be accessed as 'variables.foo'.</li>
         *                   <li>'authorizer' - A CEL Authorizer. May be used to perform authorization checks for the principal (user or service account) of the request.
         *                   See https://pkg.go.dev/k8s.io/apiserver/pkg/cel/library#Authz</li>
         *                   <li>'authorizer.requestResource' - A CEL ResourceCheck constructed from the 'authorizer' and configured with the
         *                   request resource.</li>
         *                   </ul>
         *                   <p>
         *                   The <code>apiVersion</code>, <code>kind</code>, <code>metadata.name</code> and <code>metadata.generateName</code> are always accessible from the root of the object. No other metadata properties are accessible.
         *                   <p>
         *                   Only property names of the form <code>[a-zA-Z_.-/][a-zA-Z0-9_.-/]*</code> are accessible. Required.
         * @return {@code this}
         */
        public Builder expression(java.lang.String expression) {
            this.expression = expression;
            return this;
        }

        /**
         * Builds the configured instance.
         * @return a new instance of {@link ApplyConfigurationV1Alpha1}
         * @throws NullPointerException if any required attribute was not provided
         */
        @Override
        public ApplyConfigurationV1Alpha1 build() {
            return new Jsii$Proxy(this);
        }
    }

    /**
     * An implementation for {@link ApplyConfigurationV1Alpha1}
     */
    @software.amazon.jsii.Internal
    final class Jsii$Proxy extends software.amazon.jsii.JsiiObject implements ApplyConfigurationV1Alpha1 {
        private final java.lang.String expression;

        /**
         * Constructor that initializes the object based on values retrieved from the JsiiObject.
         * @param objRef Reference to the JSII managed object.
         */
        protected Jsii$Proxy(final software.amazon.jsii.JsiiObjectRef objRef) {
            super(objRef);
            this.expression = software.amazon.jsii.Kernel.get(this, "expression", software.amazon.jsii.NativeType.forClass(java.lang.String.class));
        }

        /**
         * Constructor that initializes the object based on literal property values passed by the {@link Builder}.
         */
        protected Jsii$Proxy(final Builder builder) {
            super(software.amazon.jsii.JsiiObject.InitializationMode.JSII);
            this.expression = builder.expression;
        }

        @Override
        public final java.lang.String getExpression() {
            return this.expression;
        }

        @Override
        @software.amazon.jsii.Internal
        public com.fasterxml.jackson.databind.JsonNode $jsii$toJson() {
            final com.fasterxml.jackson.databind.ObjectMapper om = software.amazon.jsii.JsiiObjectMapper.INSTANCE;
            final com.fasterxml.jackson.databind.node.ObjectNode data = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();

            if (this.getExpression() != null) {
                data.set("expression", om.valueToTree(this.getExpression()));
            }

            final com.fasterxml.jackson.databind.node.ObjectNode struct = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            struct.set("fqn", om.valueToTree("k8s.ApplyConfigurationV1Alpha1"));
            struct.set("data", data);

            final com.fasterxml.jackson.databind.node.ObjectNode obj = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            obj.set("$jsii.struct", struct);

            return obj;
        }

        @Override
        public final boolean equals(final java.lang.Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;

            ApplyConfigurationV1Alpha1.Jsii$Proxy that = (ApplyConfigurationV1Alpha1.Jsii$Proxy) o;

            return this.expression != null ? this.expression.equals(that.expression) : that.expression == null;
        }

        @Override
        public final int hashCode() {
            int result = this.expression != null ? this.expression.hashCode() : 0;
            return result;
        }
    }
}
