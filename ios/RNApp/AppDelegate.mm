#import "AppDelegate.h"

#import <React/RCTBundleURLProvider.h>
#import <BackgroundTasks/BackgroundTasks.h>
#import <React/RCTBridgeModule.h>

static NSString * const kSleepMonitorProcessingTaskIdentifier = @"com.rnapp.sleepmonitor.process";

@interface SleepMonitorModule : NSObject <RCTBridgeModule>
@end

@implementation SleepMonitorModule

RCT_EXPORT_MODULE();

RCT_EXPORT_METHOD(startSleepMonitoring)
{
  dispatch_async(dispatch_get_main_queue(), ^{
    AppDelegate *appDelegate = (AppDelegate *)[UIApplication sharedApplication].delegate;
    [appDelegate scheduleSleepMonitoringTasks];
  });
}

RCT_EXPORT_METHOD(stopSleepMonitoring)
{
  dispatch_async(dispatch_get_main_queue(), ^{
    AppDelegate *appDelegate = (AppDelegate *)[UIApplication sharedApplication].delegate;
    [appDelegate stopSleepMonitoringTasks];
  });
}

@end

@implementation AppDelegate

- (BOOL)application:(UIApplication *)application didFinishLaunchingWithOptions:(NSDictionary *)launchOptions
{
  self.moduleName = @"RNApp";
  self.initialProps = @{};
  [self setupSleepMonitoringBackgroundTasks];

  return [super application:application didFinishLaunchingWithOptions:launchOptions];
}

- (void)setupSleepMonitoringBackgroundTasks
{
  if (@available(iOS 13.0, *)) {
    [[BGTaskScheduler sharedScheduler] registerForTaskWithIdentifier:kSleepMonitorProcessingTaskIdentifier usingQueue:nil launchHandler:^(__kindof BGTask *task) {
      [self handleSleepProcessingTask:(BGProcessingTask *)task];
    }];
  }

  [[UIApplication sharedApplication] setMinimumBackgroundFetchInterval:UIApplicationBackgroundFetchIntervalMinimum];
  [self scheduleSleepMonitoringTasks];
}

- (void)application:(UIApplication *)application performFetchWithCompletionHandler:(void (^)(UIBackgroundFetchResult))completionHandler
{
  NSLog(@"[SleepMonitor] background fetch triggered");
  [self performSleepMonitoringWorkWithCompletion:^(BOOL success) {
    completionHandler(success ? UIBackgroundFetchResultNewData : UIBackgroundFetchResultNoData);
  }];
}

- (void)handleSleepProcessingTask:(BGProcessingTask *)task API_AVAILABLE(ios(13.0))
{
  NSLog(@"[SleepMonitor] BGProcessing task started");
  [self scheduleSleepMonitoringTasks];

  task.expirationHandler = ^{
    NSLog(@"[SleepMonitor] BGProcessing task expired");
  };

  dispatch_async(dispatch_get_global_queue(DISPATCH_QUEUE_PRIORITY_DEFAULT, 0), ^{
    [self performSleepMonitoringWorkWithCompletion:^(BOOL success) {
      [task setTaskCompletedWithSuccess:success];
    }];
  });
}

- (void)performSleepMonitoringWorkWithCompletion:(void (^)(BOOL success))completion
{
  // TODO: 在这里添加实际的睡眠监测逻辑，例如读取传感器、HealthKit 数据或上传状态。
  NSLog(@"[SleepMonitor] 执行睡眠监测工作");
  completion(YES);
}

- (void)scheduleSleepMonitoringTasks
{
  if (@available(iOS 13.0, *)) {
    BGProcessingTaskRequest *request = [[BGProcessingTaskRequest alloc] initWithIdentifier:kSleepMonitorProcessingTaskIdentifier];
    request.requiresNetworkConnectivity = NO;
    request.requiresExternalPower = NO;
    request.earliestBeginDate = [NSDate dateWithTimeIntervalSinceNow:15 * 60];

    NSError *error = nil;
    if (![[BGTaskScheduler sharedScheduler] submitTaskRequest:request error:&error]) {
      NSLog(@"[SleepMonitor] 无法调度 BGProcessing 任务: %@", error);
    }
  }
}

- (void)stopSleepMonitoringTasks
{
  if (@available(iOS 13.0, *)) {
    [[BGTaskScheduler sharedScheduler] cancelTaskRequestWithIdentifier:kSleepMonitorProcessingTaskIdentifier];
  }
  [[UIApplication sharedApplication] setMinimumBackgroundFetchInterval:UIApplicationBackgroundFetchIntervalNever];
}

- (NSURL *)sourceURLForBridge:(RCTBridge *)bridge
{
#if DEBUG
  return [[RCTBundleURLProvider sharedSettings] jsBundleURLForBundleRoot:@"index"];
#else
  return [[NSBundle mainBundle] URLForResource:@"main" withExtension:@"jsbundle"];
#endif
}

@end
