package org.patientManagement;

import software.amazon.awscdk.App;
import software.amazon.awscdk.AppProps;
import software.amazon.awscdk.BootstraplessSynthesizer;
import software.amazon.awscdk.StackProps;

public class Main {
    private static final String OUTPUT_FILE_REL_PATH = "./cdk.out";
    private static final String STACK_ID = "aws-patient-management-stack";
    private static final AppProps appProps = AppProps.builder().outdir(OUTPUT_FILE_REL_PATH).build();
    private static final StackProps stackProps = StackProps.builder().synthesizer(new BootstraplessSynthesizer()).build();

    public static void main(String[] args) {
        App app = new App(appProps);
        new AwsCloudFormationStack(app, STACK_ID, stackProps);
        System.out.println("App synthesizing...");
        app.synth();
    }
}