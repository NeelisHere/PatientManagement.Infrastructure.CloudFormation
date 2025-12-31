package org.patientManagement.Ecs;

import com.amazonaws.services.opsworks.model.EcsCluster;
import org.patientManagement.AwsCloudFormationStack;
import software.amazon.awscdk.Duration;
import software.amazon.awscdk.RemovalPolicy;
import software.amazon.awscdk.services.ecs.*;
import software.amazon.awscdk.services.ecs.patterns.ApplicationLoadBalancedFargateService;
import software.amazon.awscdk.services.logs.LogGroup;
import software.amazon.awscdk.services.logs.RetentionDays;
import software.constructs.Construct;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public class PatientManagementEcs {
    private static final String ECS_CLUSTER_ID = "PatientManagement.ECS-Cluster";
    private static final String CLOUDMAP_NAMESPACE_ID = "patient-management.local";
    private static final Map<String, String> ENV_VARS = Map.of();
    private static final String BILLING_SERVICE = "billing-service";
    private static final String BILLING_IMAGE = "npaulhere/billing-service";

    private static final String NOTIFICATION_SERVICE = "notification-service";
    private static final String NOTIFICATION_IMAGE = "npaulhere/notification-service";

    private static final String PATIENT_SERVICE = "patient-service";
    private static final String PATIENT_IMAGE = "npaulhere/patient-service";

    private static final String AUTH_SERVICE = "auth-service";
    private static final String AUTH_IMAGE = "npaulhere/auth-service";

    private static final String API_GATEWAY_SERVICE = "api-gateway";
    private static final String API_GATEWAY_IMAGE = "npaulhere/api-gateway";
    private static final int API_GATEWAY_PORT = 8080;

    private final Cluster ecsCluster;

    public PatientManagementEcs(AwsCloudFormationStack stackRef) {
        this.ecsCluster = Cluster.Builder.create(stackRef, ECS_CLUSTER_ID)
                .defaultCloudMapNamespace(CloudMapNamespaceOptions.builder().name(CLOUDMAP_NAMESPACE_ID).build())
                .build();
        createBillingService(stackRef);
        createNotificationService(stackRef);
        createPatientService(stackRef);
        createAuthService(stackRef);
        createApiGatewayService(stackRef);
    }

    public Construct createBillingService(AwsCloudFormationStack stackRef) {
        return createService(stackRef, BILLING_SERVICE, BILLING_IMAGE, List.of(8082, 8888));
    }
    public Construct createNotificationService(AwsCloudFormationStack stackRef) {
        return createService(stackRef, NOTIFICATION_SERVICE, NOTIFICATION_IMAGE, List.of(8083));
    }
    public Construct createPatientService(AwsCloudFormationStack stackRef) {
        return createService(stackRef, PATIENT_SERVICE, PATIENT_IMAGE, List.of(8081, 8888));
    }
    public Construct createAuthService(AwsCloudFormationStack stackRef) {
        return createService(stackRef, AUTH_SERVICE, AUTH_IMAGE, List.of(8084));
    }

    public Cluster getEcsCluster() {
        return ecsCluster;
    }

    public LogDriver getLogDriver(AwsCloudFormationStack stackRef, String serviceId, String imageName) {
        LogGroup logGroup = LogGroup.Builder.create(stackRef, serviceId + "LogGroup")
                .logGroupName("/ecs/" + serviceId)
                .removalPolicy(RemovalPolicy.DESTROY)
                .retention(RetentionDays.ONE_DAY)
                .build();
        AwsLogDriverProps awsLogDriverProps = AwsLogDriverProps.builder().logGroup(logGroup).streamPrefix(imageName).build();
        return LogDriver.awsLogs(awsLogDriverProps);
    }

    public Construct createService(AwsCloudFormationStack stackRef, String serviceId, String imageName, List<Integer> ports) {
        List<PortMapping> portMappings = ports.stream()
                .map(port -> PortMapping.builder().containerPort(port).hostPort(port).protocol(Protocol.TCP).build())
                .toList();

        ContainerDefinitionOptions containerDefinitionOptions = ContainerDefinitionOptions.builder()
                .image(ContainerImage.fromRegistry(imageName))
                .portMappings(portMappings)
                .logging(getLogDriver(stackRef, serviceId, imageName))
                .environment(ENV_VARS)
                .build();

        FargateTaskDefinition taskDefinition = FargateTaskDefinition.Builder.create(stackRef, serviceId + "Task")
                .cpu(256)
                .memoryLimitMiB(512)
                .build();
        taskDefinition.addContainer(serviceId + "Container", containerDefinitionOptions);

        return FargateService.Builder.create(stackRef, serviceId)
                .cluster(ecsCluster)
                .serviceName(serviceId)
                .taskDefinition(taskDefinition)
                .cloudMapOptions(CloudMapOptions.builder().name(serviceId).build())
                .assignPublicIp(false)
                .build();
    }

    public Construct createApiGatewayService(AwsCloudFormationStack stackRef) {
        List<PortMapping> portMappings = Stream.of(API_GATEWAY_PORT)
                .map(port -> PortMapping.builder()
                        .containerPort(port)
                        .hostPort(port)
                        .protocol(Protocol.TCP)
                        .build()).toList();

        ContainerDefinitionOptions containerOptions =
                ContainerDefinitionOptions.builder()
                        .image(ContainerImage.fromRegistry(API_GATEWAY_IMAGE))
                        .environment(Map.of("SPRING_PROFILES_ACTIVE", "prod"))
                        .portMappings(portMappings)
                        .logging(getLogDriver(stackRef, API_GATEWAY_SERVICE, API_GATEWAY_IMAGE))
                        .build();

        FargateTaskDefinition taskDefinition =
                FargateTaskDefinition.Builder.create(stackRef, API_GATEWAY_SERVICE + "Task")
                        .cpu(256)
                        .memoryLimitMiB(512)
                        .build();
        taskDefinition.addContainer(API_GATEWAY_SERVICE + "Container", containerOptions);

        ApplicationLoadBalancedFargateService service = ApplicationLoadBalancedFargateService.Builder.create(stackRef, API_GATEWAY_SERVICE)
                        .cluster(ecsCluster)
                        .serviceName(API_GATEWAY_SERVICE)
                        .taskDefinition(taskDefinition)
                        .desiredCount(1)
                        .healthCheckGracePeriod(Duration.seconds(60))
                        .publicLoadBalancer(true)
                        .build();
        service.getTargetGroup().configureHealthCheck(
                software.amazon.awscdk.services.elasticloadbalancingv2.HealthCheck.builder()
                        .path("/actuator/health")
                        .healthyHttpCodes("200")
                        .build()
        );
        return service;
    }
}
