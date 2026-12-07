import 'package:flutter/material.dart';
import '../core/theme/app_colors.dart';
import '../core/theme/app_theme.dart';
import 'router.dart';

/// Root widget for the Smart Grievance application.
class SmartGrievanceApp extends StatelessWidget {
  const SmartGrievanceApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Smart Grievance',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.light,
      initialRoute: AppRouter.splash,
      routes: AppRouter.routes,
      builder: (context, child) {
        if (child == null) return const SizedBox.shrink();

        return LayoutBuilder(
          builder: (context, constraints) {
            // On desktop/web viewports, render full-height in a clean
            // mobile-proportioned container without a fake phone bezel.
            if (constraints.maxWidth > 480) {
              const double appWidth = 440.0;
              final double appHeight = constraints.maxHeight;

              return ColoredBox(
                color: AppColors.background,
                child: Center(
                  child: Container(
                    width: appWidth,
                    height: appHeight,
                    decoration: BoxDecoration(
                      color: AppColors.background,
                      border: Border.symmetric(
                        vertical: BorderSide(
                          color: const Color(0xFFE5E9E6).withValues(alpha: 0.8),
                        ),
                      ),
                    ),
                    clipBehavior: Clip.antiAlias,
                    child: MediaQuery(
                      data: MediaQuery.of(context).copyWith(
                        size: Size(appWidth, appHeight),
                      ),
                      child: child,
                    ),
                  ),
                ),
              );
            }

            // On mobile screens, render full-bleed.
            return child;
          },
        );
      },
    );
  }
}
